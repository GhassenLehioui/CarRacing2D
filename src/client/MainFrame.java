package client;

import common.Constants;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.datatransfer.StringSelection;
import java.awt.event.*;
import java.io.IOException;

/**
 * Fenêtre principale. CardLayout entre :
 *  - AUTH  : login / signup (onglets)
 *  - LOBBY : créer / rejoindre une course (onglets)
 *  - ROOM  : salle d'attente persistante (code visible, statut, prêt/démarrer)
 *  - GAME  : course en cours
 *  - END   : fin de manche -> Rejouer (room conservée) ou Quitter
 *
 * UX : la course (room) reste vivante entre les manches. L'hôte peut
 * relancer via "Rejouer". Si l'invité quitte, la room reste ouverte ;
 * un autre joueur peut rejoindre avec le même code.
 */
public class MainFrame extends JFrame {
    // === Palette sombre ===
    private static final Color BG       = new Color(18, 22, 32);
    private static final Color SURFACE  = new Color(28, 34, 48);
    private static final Color SURFACE2 = new Color(38, 46, 64);
    private static final Color ACCENT   = new Color(255, 99, 71);   // tomato
    private static final Color ACCENT2  = new Color(80, 180, 255);  // bleu
    private static final Color TEXT     = new Color(232, 236, 244);
    private static final Color MUTED    = new Color(160, 168, 184);
    private static final Color OK       = new Color(80, 220, 130);

    private final CardLayout cards = new CardLayout();
    private final JPanel root = new JPanel(cards);

    private NetClient net;
    private int playerId = -1;
    private String playerName = "?";
    private int score = 0;

    // ---------- Auth ----------
    private final JTextField fLoginNom = new JTextField(16);
    private final JPasswordField fLoginPwd = new JPasswordField(16);
    private final JTextField fSuNom = new JTextField(16);
    private final JTextField fSuPrenom = new JTextField(16);
    private final JPasswordField fSuPwd = new JPasswordField(16);
    private final JLabel authStatus = new JLabel(" ", SwingConstants.CENTER);

    // ---------- Lobby ----------
    private final JLabel lblWelcome = new JLabel("", SwingConstants.CENTER);
    private final JLabel lblScoreBig = new JLabel("", SwingConstants.CENTER);
    private final JTextField fCourseName = new JTextField(14);
    private final JComboBox<String> cbTrack = new JComboBox<>(new String[]{
            "🏁  Ovale Classique", "🐍  Serpent Sinueux", "♾  Huit Infini"});
    private final JTextField fCode = new JTextField(8);
    private final JLabel lblLobbyStatus = new JLabel(" ", SwingConstants.CENTER);

    // ---------- Room ----------
    private final JLabel lblRoomTitle  = new JLabel(" ", SwingConstants.CENTER);
    private final JLabel lblRoomCode   = new JLabel(" ", SwingConstants.CENTER);
    private final JLabel lblRoomTrack  = new JLabel(" ", SwingConstants.CENTER);
    private final JLabel lblHostChip   = new JLabel(" ", SwingConstants.CENTER);
    private final JLabel lblGuestChip  = new JLabel(" ", SwingConstants.CENTER);
    private final JLabel lblRoomStatus = new JLabel(" ", SwingConstants.CENTER);
    private final JButton btnReady = primaryButton("✓  Je suis prêt");
    private final JButton btnStart = primaryButton("▶  Démarrer la course");
    private final JButton btnRoomLeave = ghostButton("✕  Quitter la course");
    private final JButton btnCopyCode  = ghostButton("Copier");

    // ---------- Game ----------
    private final GamePanel gamePanel = new GamePanel();

    // ---------- End ----------
    private final JLabel lblEnd = new JLabel(" ", SwingConstants.CENTER);
    private final JLabel lblEndScore = new JLabel(" ", SwingConstants.CENTER);
    private final JButton btnPlayAgain = primaryButton("↻  Rejouer");
    private final JButton btnEndLeave  = ghostButton("✕  Quitter la course");
    private final JLabel lblEndHint = new JLabel(" ", SwingConstants.CENTER);

    private boolean isHost = false;
    private String currentCode = "";
    private String currentCourseName = "";
    private int currentTrackId = 1;

    public MainFrame() {
        super("Car Racing 2D");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        getContentPane().setBackground(BG);

        root.setBackground(BG);
        root.add(buildAuth(),  "AUTH");
        root.add(buildLobby(), "LOBBY");
        root.add(buildRoom(),  "ROOM");
        root.add(wrapGame(),   "GAME");
        root.add(buildEnd(),   "END");
        add(root);
        cards.show(root, "AUTH");

        setupKeys();
        setSize(900, 680);
        setMinimumSize(new Dimension(820, 620));
        setLocationRelativeTo(null);

        String host = JOptionPane.showInputDialog(this, "Adresse du serveur :", "localhost");
        if (host == null) System.exit(0);
        net = new NetClient(this::onMessage);
        try {
            net.connect(host, Constants.DEFAULT_PORT);
        } catch (IOException e) {
            JOptionPane.showMessageDialog(this, "Connexion impossible: " + e.getMessage());
            System.exit(1);
        }
    }

    // ====================================================================
    // Helpers UI
    // ====================================================================
    private static JButton primaryButton(String text) {
        JButton b = new JButton(text);
        b.setFont(new Font("SansSerif", Font.BOLD, 14));
        b.setForeground(Color.WHITE);
        b.setBackground(ACCENT);
        b.setFocusPainted(false);
        b.setBorder(new EmptyBorder(10, 22, 10, 22));
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return b;
    }
    private static JButton ghostButton(String text) {
        JButton b = new JButton(text);
        b.setFont(new Font("SansSerif", Font.PLAIN, 13));
        b.setForeground(TEXT);
        b.setBackground(SURFACE2);
        b.setFocusPainted(false);
        b.setBorder(new EmptyBorder(8, 18, 8, 18));
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return b;
    }
    private static JLabel sectionTitle(String s, int size, Color c) {
        JLabel l = new JLabel(s, SwingConstants.CENTER);
        l.setFont(new Font("SansSerif", Font.BOLD, size));
        l.setForeground(c);
        return l;
    }
    private static JPanel card(LayoutManager lm) {
        JPanel p = new JPanel(lm);
        p.setBackground(SURFACE);
        p.setBorder(new EmptyBorder(24, 28, 24, 28));
        return p;
    }
    private static void styleField(JTextField f) {
        f.setBackground(SURFACE2);
        f.setForeground(TEXT);
        f.setCaretColor(TEXT);
        f.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(60, 70, 90)),
                new EmptyBorder(8, 10, 8, 10)));
    }
    private static JLabel formLabel(String s) {
        JLabel l = new JLabel(s);
        l.setForeground(MUTED);
        l.setFont(new Font("SansSerif", Font.PLAIN, 13));
        return l;
    }

    // ====================================================================
    // AUTH
    // ====================================================================
    private JPanel buildAuth() {
        JPanel wrap = new JPanel(new GridBagLayout());
        wrap.setBackground(BG);

        JPanel cardP = card(new BorderLayout(0, 14));
        cardP.setPreferredSize(new Dimension(440, 560));

        JLabel title = sectionTitle("🏎  CAR RACING 2D", 28, ACCENT);
        JLabel sub   = sectionTitle("Course multijoueur — 1v1", 13, MUTED);
        JPanel head = new JPanel(new GridLayout(2, 1, 0, 4));
        head.setOpaque(false);
        head.add(title); head.add(sub);
        cardP.add(head, BorderLayout.NORTH);

        JTabbedPane tabs = new JTabbedPane();
        tabs.setBackground(SURFACE);
        tabs.setForeground(TEXT);
        tabs.addTab("Connexion", buildLoginTab());
        tabs.addTab("Créer un compte", buildSignupTab());
        cardP.add(tabs, BorderLayout.CENTER);

        authStatus.setForeground(ACCENT);
        authStatus.setFont(new Font("SansSerif", Font.PLAIN, 12));
        cardP.add(authStatus, BorderLayout.SOUTH);

        wrap.add(cardP);
        return wrap;
    }
    private JPanel buildLoginTab() {
        JPanel p = new JPanel(new GridBagLayout());
        p.setBackground(SURFACE);
        GridBagConstraints g = new GridBagConstraints();
        g.insets = new Insets(8, 8, 8, 8); g.anchor = GridBagConstraints.WEST;
        g.gridx = 0; g.gridy = 0; p.add(formLabel("Nom d'utilisateur"), g);
        g.gridy++; styleField(fLoginNom); p.add(fLoginNom, g);
        g.gridy++; p.add(formLabel("Mot de passe"), g);
        g.gridy++; styleField(fLoginPwd); p.add(fLoginPwd, g);
        g.gridy++; g.fill = GridBagConstraints.HORIZONTAL;
        JButton login = primaryButton("Se connecter");
        p.add(login, g);
        login.addActionListener(e -> {
            String n = fLoginNom.getText().trim();
            String pw = new String(fLoginPwd.getPassword());
            if (n.isEmpty() || pw.isEmpty()) { authStatus.setText("Nom et mot de passe requis"); return; }
            authStatus.setText(" ");
            net.send("C_LOGIN|" + n + "|" + pw);
        });
        return p;
    }
    private JPanel buildSignupTab() {
        JPanel p = new JPanel(new GridBagLayout());
        p.setBackground(SURFACE);
        GridBagConstraints g = new GridBagConstraints();
        g.insets = new Insets(4, 8, 4, 8); g.anchor = GridBagConstraints.WEST;
        g.gridx = 0; g.gridy = 0; p.add(formLabel("Nom d'utilisateur"), g);
        g.gridy++; styleField(fSuNom); p.add(fSuNom, g);
        g.gridy++; p.add(formLabel("Prénom"), g);
        g.gridy++; styleField(fSuPrenom); p.add(fSuPrenom, g);
        g.gridy++; p.add(formLabel("Mot de passe (≥ 3 caractères)"), g);
        g.gridy++; styleField(fSuPwd); p.add(fSuPwd, g);
        g.gridy++; g.fill = GridBagConstraints.HORIZONTAL; g.insets = new Insets(12, 8, 4, 8);
        JButton signup = primaryButton("Créer le compte");
        signup.setPreferredSize(new Dimension(0, 40));
        p.add(signup, g);
        signup.addActionListener(e -> {
            String n = fSuNom.getText().trim();
            String pn = fSuPrenom.getText().trim();
            String pw = new String(fSuPwd.getPassword());
            if (n.isEmpty() || pn.isEmpty() || pw.length() < 3) {
                authStatus.setText("Tous les champs requis, mot de passe ≥ 3 caractères"); return;
            }
            authStatus.setText(" ");
            net.send("C_SIGNUP|" + n + "|" + pn + "|" + pw);
        });
        return p;
    }

    // ====================================================================
    // LOBBY (créer / rejoindre)
    // ====================================================================
    private JPanel buildLobby() {
        JPanel wrap = new JPanel(new BorderLayout());
        wrap.setBackground(BG);
        wrap.setBorder(new EmptyBorder(24, 24, 24, 24));

        // Bandeau profil
        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        lblWelcome.setForeground(TEXT);
        lblWelcome.setFont(new Font("SansSerif", Font.BOLD, 22));
        lblWelcome.setHorizontalAlignment(SwingConstants.LEFT);
        lblScoreBig.setForeground(ACCENT2);
        lblScoreBig.setFont(new Font("SansSerif", Font.BOLD, 16));
        lblScoreBig.setHorizontalAlignment(SwingConstants.RIGHT);
        header.add(lblWelcome, BorderLayout.WEST);
        header.add(lblScoreBig, BorderLayout.EAST);
        wrap.add(header, BorderLayout.NORTH);

        // Onglets
        JTabbedPane tabs = new JTabbedPane();
        tabs.setBackground(SURFACE);
        tabs.setForeground(TEXT);
        tabs.addTab("➕  Créer une course", buildCreateCard());
        tabs.addTab("🔗  Rejoindre une course", buildJoinCard());
        wrap.add(tabs, BorderLayout.CENTER);

        // Footer : touches + statut
        JPanel footer = new JPanel(new BorderLayout());
        footer.setOpaque(false);
        footer.setBorder(new EmptyBorder(12, 0, 0, 0));
        JButton bKeys = ghostButton("⌨  Touches : " + KeyConfig.label());
        bKeys.addActionListener(e -> {
            new KeyConfigDialog(this).setVisible(true);
            bKeys.setText("⌨  Touches : " + KeyConfig.label());
        });
        footer.add(bKeys, BorderLayout.WEST);
        lblLobbyStatus.setForeground(MUTED);
        footer.add(lblLobbyStatus, BorderLayout.CENTER);
        wrap.add(footer, BorderLayout.SOUTH);

        return wrap;
    }
    private JPanel buildCreateCard() {
        JPanel p = card(new GridBagLayout());
        GridBagConstraints g = new GridBagConstraints();
        g.insets = new Insets(8, 8, 8, 8); g.anchor = GridBagConstraints.WEST;
        g.gridx = 0; g.gridy = 0; g.gridwidth = 2;
        p.add(sectionTitle("Créez votre propre course", 18, TEXT), g);
        g.gridwidth = 1; g.gridy++;
        p.add(formLabel("Nom de la course"), g);
        g.gridx = 1; styleField(fCourseName); p.add(fCourseName, g);
        g.gridx = 0; g.gridy++;
        p.add(formLabel("Choisissez la piste"), g);
        g.gridx = 1; cbTrack.setBackground(SURFACE2); cbTrack.setForeground(TEXT); p.add(cbTrack, g);
        g.gridx = 0; g.gridy++; g.gridwidth = 2; g.fill = GridBagConstraints.HORIZONTAL;
        JButton bCreate = primaryButton("Créer la course");
        p.add(bCreate, g);
        bCreate.addActionListener(e -> {
            String n = fCourseName.getText().trim();
            if (n.isEmpty()) { lblLobbyStatus.setText("⚠  Nom de course requis"); return; }
            lblLobbyStatus.setText(" ");
            net.send("C_CREATE|" + n + "|" + (cbTrack.getSelectedIndex() + 1));
        });
        return p;
    }
    private JPanel buildJoinCard() {
        JPanel p = card(new GridBagLayout());
        GridBagConstraints g = new GridBagConstraints();
        g.insets = new Insets(8, 8, 8, 8); g.anchor = GridBagConstraints.WEST;
        g.gridx = 0; g.gridy = 0; g.gridwidth = 2;
        p.add(sectionTitle("Rejoindre avec un code", 18, TEXT), g);
        g.gridy++; p.add(formLabel("Demandez le code à votre adversaire"), g);
        g.gridwidth = 1; g.gridy++;
        p.add(formLabel("Code"), g);
        styleField(fCode);
        fCode.setFont(new Font("Monospaced", Font.BOLD, 22));
        fCode.setHorizontalAlignment(JTextField.CENTER);
        g.gridx = 1; p.add(fCode, g);
        g.gridx = 0; g.gridy++; g.gridwidth = 2; g.fill = GridBagConstraints.HORIZONTAL;
        JButton bJoin = primaryButton("Rejoindre");
        p.add(bJoin, g);
        bJoin.addActionListener(e -> {
            String c = fCode.getText().trim().toUpperCase();
            if (c.isEmpty()) { lblLobbyStatus.setText("⚠  Code requis"); return; }
            lblLobbyStatus.setText(" ");
            net.send("C_JOIN|" + c);
        });
        return p;
    }

    // ====================================================================
    // ROOM (salle d'attente persistante)
    // ====================================================================
    private JPanel buildRoom() {
        JPanel wrap = new JPanel(new BorderLayout());
        wrap.setBackground(BG);
        wrap.setBorder(new EmptyBorder(24, 24, 24, 24));

        JPanel cardP = card(new BorderLayout(0, 16));

        // En-tête
        JPanel head = new JPanel(new GridLayout(3, 1, 0, 6));
        head.setOpaque(false);
        lblRoomTitle.setForeground(TEXT);
        lblRoomTitle.setFont(new Font("SansSerif", Font.BOLD, 22));
        lblRoomTrack.setForeground(MUTED);
        lblRoomTrack.setFont(new Font("SansSerif", Font.PLAIN, 13));
        head.add(lblRoomTitle);
        head.add(lblRoomTrack);
        cardP.add(head, BorderLayout.NORTH);

        // Centre : code + joueurs
        JPanel center = new JPanel();
        center.setOpaque(false);
        center.setLayout(new BoxLayout(center, BoxLayout.Y_AXIS));

        JPanel codeBox = new JPanel(new BorderLayout(10, 0));
        codeBox.setBackground(SURFACE2);
        codeBox.setBorder(new EmptyBorder(14, 18, 14, 18));
        JLabel codeLab = new JLabel("CODE  ");
        codeLab.setForeground(MUTED);
        codeLab.setFont(new Font("SansSerif", Font.BOLD, 12));
        lblRoomCode.setForeground(ACCENT);
        lblRoomCode.setFont(new Font("Monospaced", Font.BOLD, 36));
        lblRoomCode.setHorizontalAlignment(SwingConstants.LEFT);
        JPanel codeLeft = new JPanel(new BorderLayout());
        codeLeft.setOpaque(false);
        codeLeft.add(codeLab, BorderLayout.NORTH);
        codeLeft.add(lblRoomCode, BorderLayout.CENTER);
        codeBox.add(codeLeft, BorderLayout.CENTER);
        codeBox.add(btnCopyCode, BorderLayout.EAST);
        btnCopyCode.addActionListener(e -> {
            Toolkit.getDefaultToolkit().getSystemClipboard()
                    .setContents(new StringSelection(currentCode), null);
            lblRoomStatus.setText("✓  Code copié dans le presse-papiers");
        });
        center.add(codeBox);
        center.add(Box.createVerticalStrut(16));

        // Chips joueurs
        JPanel players = new JPanel(new GridLayout(1, 2, 12, 0));
        players.setOpaque(false);
        lblHostChip.setOpaque(true);
        lblHostChip.setBackground(SURFACE2);
        lblHostChip.setForeground(TEXT);
        lblHostChip.setBorder(new EmptyBorder(14, 12, 14, 12));
        lblHostChip.setFont(new Font("SansSerif", Font.BOLD, 14));
        lblGuestChip.setOpaque(true);
        lblGuestChip.setBackground(SURFACE2);
        lblGuestChip.setForeground(MUTED);
        lblGuestChip.setBorder(new EmptyBorder(14, 12, 14, 12));
        lblGuestChip.setFont(new Font("SansSerif", Font.BOLD, 14));
        players.add(lblHostChip);
        players.add(lblGuestChip);
        center.add(players);
        center.add(Box.createVerticalStrut(14));

        lblRoomStatus.setForeground(OK);
        lblRoomStatus.setFont(new Font("SansSerif", Font.PLAIN, 13));
        center.add(lblRoomStatus);

        cardP.add(center, BorderLayout.CENTER);

        // Boutons bas
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.CENTER, 14, 8));
        buttons.setOpaque(false);
        btnReady.setEnabled(false);
        btnStart.setEnabled(false);
        buttons.add(btnReady);
        buttons.add(btnStart);
        buttons.add(btnRoomLeave);
        cardP.add(buttons, BorderLayout.SOUTH);

        btnReady.addActionListener(e -> { net.send("C_READY"); btnReady.setEnabled(false); });
        btnStart.addActionListener(e -> { net.send("C_START"); btnStart.setEnabled(false); });
        btnRoomLeave.addActionListener(e -> {
            net.send("C_LEAVE");
            cards.show(root, "LOBBY");
            requestFocusInWindow();
        });

        wrap.add(cardP, BorderLayout.CENTER);
        return wrap;
    }

    private JPanel wrapGame() {
        JPanel p = new JPanel(new BorderLayout());
        p.setBackground(BG);
        p.add(gamePanel, BorderLayout.CENTER);
        return p;
    }

    // ====================================================================
    // END
    // ====================================================================
    private JPanel buildEnd() {
        JPanel wrap = new JPanel(new GridBagLayout());
        wrap.setBackground(BG);

        JPanel cardP = card(new GridBagLayout());
        cardP.setPreferredSize(new Dimension(520, 380));
        GridBagConstraints g = new GridBagConstraints();
        g.gridx = 0; g.gridy = 0; g.insets = new Insets(8, 8, 8, 8);

        lblEnd.setForeground(Color.WHITE);
        lblEnd.setFont(new Font("SansSerif", Font.BOLD, 32));
        cardP.add(lblEnd, g);
        g.gridy++;
        lblEndScore.setForeground(MUTED);
        lblEndScore.setFont(new Font("SansSerif", Font.PLAIN, 16));
        cardP.add(lblEndScore, g);
        g.gridy++;
        lblEndHint.setForeground(ACCENT2);
        lblEndHint.setFont(new Font("SansSerif", Font.ITALIC, 13));
        cardP.add(lblEndHint, g);

        g.gridy++;
        JPanel row = new JPanel(new FlowLayout(FlowLayout.CENTER, 14, 0));
        row.setOpaque(false);
        row.add(btnPlayAgain);
        row.add(btnEndLeave);
        cardP.add(row, g);

        btnPlayAgain.addActionListener(e -> {
            if (isHost) {
                // L'hôte attend que l'invité clique Prêt à nouveau dans la Room
                cards.show(root, "ROOM");
                lblRoomStatus.setText("Nouvelle manche ! En attente que l'invité soit prêt...");
                btnReady.setEnabled(false);
                btnStart.setEnabled(false);
                requestFocusInWindow();
            } else {
                // L'invité revient dans la room et peut cliquer Prêt
                cards.show(root, "ROOM");
                lblRoomStatus.setText("Nouvelle manche ! Cliquez sur Prêt.");
                btnReady.setEnabled(true);
                requestFocusInWindow();
            }
        });
        btnEndLeave.addActionListener(e -> {
            net.send("C_LEAVE");
            cards.show(root, "LOBBY");
            requestFocusInWindow();
        });

        wrap.add(cardP);
        return wrap;
    }

    // ====================================================================
    // Inputs clavier
    // ====================================================================
    private void setupKeys() {
        Timer t = new Timer(33, e -> {
            if (!gameKeysActive) return;
            net.send("C_INPUT|" + (left ? 1 : 0) + "|" + (right ? 1 : 0));
        });
        t.start();
        addKeyListener(new KeyAdapter() {
            @Override public void keyPressed(KeyEvent e) { setKey(e.getKeyCode(), true); }
            @Override public void keyReleased(KeyEvent e) { setKey(e.getKeyCode(), false); }
        });
        setFocusable(true);
        addWindowFocusListener(new WindowAdapter() {
            @Override public void windowGainedFocus(WindowEvent e) { requestFocusInWindow(); }
        });
    }
    private boolean left, right, gameKeysActive;
    private void setKey(int code, boolean v) {
        if (code == KeyConfig.leftKey  || code == KeyEvent.VK_Q) left = v;
        if (code == KeyConfig.rightKey || code == KeyEvent.VK_D) right = v;
    }

    // ====================================================================
    // Réception serveur
    // ====================================================================
    private void onMessage(String line) {
        SwingUtilities.invokeLater(() -> handle(line));
    }
    private void handle(String line) {
        String[] p = line.split("\\|", -1);
        switch (p[0]) {
            case "S_AUTH_OK":
                playerId = Integer.parseInt(p[1]);
                playerName = p[2];
                score = Integer.parseInt(p[3]);
                lblWelcome.setText("Bienvenue, " + playerName);
                lblScoreBig.setText("★ Score : " + score);
                cards.show(root, "LOBBY");
                requestFocusInWindow();
                break;
            case "S_AUTH_ERR":
                authStatus.setText("⚠  " + p[1]);
                break;
            case "S_CREATED":
                isHost = true;
                currentCode = p[1];
                currentCourseName = p[2];
                currentTrackId = Integer.parseInt(p[3]);
                showRoom();
                lblRoomStatus.setText("⏳  En attente d'un autre joueur...");
                break;
            case "S_JOINED":
                isHost = false;
                currentCode = p[1];
                currentCourseName = p[2];
                currentTrackId = Integer.parseInt(p[3]);
                showRoom();
                lblRoomStatus.setText("Cliquez sur \"Je suis prêt\" pour commencer.");
                btnReady.setEnabled(true);
                break;
            case "S_JOIN_ERR":
                lblLobbyStatus.setText("⚠  " + p[1]);
                break;
            case "S_LOBBY": {
                String h = p[1], gst = p[2];
                boolean ready = "1".equals(p[3]);
                lblHostChip.setText("👑  " + h + "  (hôte)");
                if ("-".equals(gst)) {
                    lblGuestChip.setText("⏳  En attente...");
                    lblGuestChip.setForeground(MUTED);
                } else {
                    lblGuestChip.setText((ready ? "✓  " : "🎮  ") + gst + (ready ? "  — Prêt" : ""));
                    lblGuestChip.setForeground(ready ? OK : TEXT);
                }
                if (isHost) {
                    btnStart.setEnabled(ready && !"-".equals(gst));
                    btnReady.setEnabled(false);
                }
                break;
            }
            case "S_COUNTDOWN": {
                int n = Integer.parseInt(p[1]);
                cards.show(root, "GAME");
                gameKeysActive = false;
                gamePanel.setCountdown(n);
                if (n > 0) SoundManager.beep();
                else { SoundManager.go(); gameKeysActive = true; }
                requestFocusInWindow();
                break;
            }
            case "S_STATE": {
                gamePanel.hideCountdown();
                int trackId = Integer.parseInt(p[1]);
                int l1 = Integer.parseInt(p[2]); int l2 = Integer.parseInt(p[3]);
                double x1 = parseD(p[4]); double y1 = parseD(p[5]); double a1 = parseD(p[6]);
                double x2 = parseD(p[7]); double y2 = parseD(p[8]); double a2 = parseD(p[9]);
                gamePanel.setState(trackId, l1, l2, x1, y1, a1, x2, y2, a2, p[10], p[11]);
                break;
            }
            case "S_END": {
                String winner = p[1];
                int s1 = Integer.parseInt(p[2]); int s2 = Integer.parseInt(p[3]);
                boolean iWon = winner.equals(playerName);
                if (iWon) { score = Math.max(0, score + 1); SoundManager.win(); }
                else      { score = Math.max(0, score - 1); SoundManager.lose(); }
                lblScoreBig.setText("★ Score : " + score);
                lblEnd.setText(iWon ? "🏆  Victoire !" : "💨  " + winner + " gagne");
                lblEnd.setForeground(iWon ? OK : ACCENT);
                lblEndScore.setText("Hôte : " + s1 + "    |    Invité : " + s2 + "    •    Votre score : " + score);
                lblEndHint.setText(isHost
                        ? "La course \"" + currentCourseName + "\" reste ouverte. Cliquez Rejouer pour relancer."
                        : "Cliquez Rejouer pour vous remettre en attente, ou Quitter.");
                cards.show(root, "END");
                gameKeysActive = false;
                break;
            }
            case "S_HOST_LEFT":
                JOptionPane.showMessageDialog(this, p[1], "Course terminée", JOptionPane.INFORMATION_MESSAGE);
                isHost = false;
                currentCode = "";
                cards.show(root, "LOBBY");
                lblLobbyStatus.setText(" ");
                requestFocusInWindow();
                break;
            case "S_INFO":
                lblRoomStatus.setText("ℹ  " + p[1]);
                break;
        }
    }

    private void showRoom() {
        lblRoomTitle.setText("🏁  " + currentCourseName);
        lblRoomCode.setText(currentCode);
        String[] tracks = {"Ovale Classique", "Serpent Sinueux", "Huit Infini"};
        lblRoomTrack.setText("Piste : " + tracks[Math.max(0, Math.min(2, currentTrackId - 1))]);
        cards.show(root, "ROOM");
        requestFocusInWindow();
    }

    private static double parseD(String s) {
        return Double.parseDouble(s.replace(',', '.').trim());
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new MainFrame().setVisible(true));
    }
}
