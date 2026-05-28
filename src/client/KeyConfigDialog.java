package client;

import javax.swing.*;
import java.awt.*;
import java.awt.event.*;

/** Petit dialogue pour reconfigurer les touches gauche / droite. */
public class KeyConfigDialog extends JDialog {
    public KeyConfigDialog(Frame parent) {
        super(parent, "Configuration des touches", true);
        setLayout(new GridLayout(3, 2, 8, 8));

        JButton bLeft  = new JButton(KeyEvent.getKeyText(KeyConfig.leftKey));
        JButton bRight = new JButton(KeyEvent.getKeyText(KeyConfig.rightKey));

        add(new JLabel("  Gauche :")); add(bLeft);
        add(new JLabel("  Droite :")); add(bRight);

        JButton ok = new JButton("Enregistrer");
        ok.addActionListener(e -> { KeyConfig.save(); dispose(); });
        add(new JLabel());
        add(ok);

        bLeft.addActionListener(e -> capture(bLeft, true));
        bRight.addActionListener(e -> capture(bRight, false));

        pack();
        setLocationRelativeTo(parent);
    }

    private void capture(JButton b, boolean left) {
        b.setText("Appuyez sur une touche...");
        b.setFocusable(true);
        b.requestFocusInWindow();
        b.addKeyListener(new KeyAdapter() {
            @Override public void keyPressed(KeyEvent e) {
                if (left) KeyConfig.leftKey = e.getKeyCode();
                else      KeyConfig.rightKey = e.getKeyCode();
                b.setText(KeyEvent.getKeyText(e.getKeyCode()));
                b.removeKeyListener(this);
            }
        });
    }
}
