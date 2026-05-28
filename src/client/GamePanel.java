package client;

import common.Constants;
import common.Track;

import javax.swing.*;
import java.awt.*;
import java.awt.geom.AffineTransform;
import java.awt.geom.Path2D;

/** Panneau qui dessine la piste et les voitures. Reçoit les mises à jour via setState(). */
public class GamePanel extends JPanel {
    private Track track;
    private double x1, y1, a1, x2, y2, a2;
    private int lap1, lap2;
    private String name1 = "P1", name2 = "P2";
    private int countdown = -1; // 3,2,1,0=GO ; -1 = caché
    private String endMessage;

    public GamePanel() {
        setPreferredSize(new Dimension(Constants.WORLD_W, Constants.WORLD_H));
        setBackground(new Color(220, 30, 90)); // fond rose façon arcade
    }

    public void setTrack(Track t) { this.track = t; repaint(); }

    public void setState(int trackId, int lap1, int lap2,
                         double x1, double y1, double a1,
                         double x2, double y2, double a2,
                         String n1, String n2) {
        if (track == null || track.id != trackId) track = Track.get(trackId);
        this.lap1 = lap1; this.lap2 = lap2;
        this.x1 = x1; this.y1 = y1; this.a1 = a1;
        this.x2 = x2; this.y2 = y2; this.a2 = a2;
        this.name1 = n1; this.name2 = n2;
        repaint();
    }

    public void setCountdown(int n) { this.countdown = n; repaint(); }
    public void hideCountdown() { this.countdown = -1; repaint(); }
    public void setEndMessage(String s) { this.endMessage = s; repaint(); }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g;
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        if (track != null) drawTrack(g2);

        drawCar(g2, x1, y1, a1, new Color(50, 130, 240));   // bleu
        drawCar(g2, x2, y2, a2, new Color(240, 80, 60));    // rouge

        // HUD
        g2.setColor(Color.WHITE);
        g2.setFont(new Font("SansSerif", Font.BOLD, 18));
        g2.drawString(name1 + "  " + lap1 + "/" + Constants.TOTAL_LAPS, 14, 24);
        String r = name2 + "  " + lap2 + "/" + Constants.TOTAL_LAPS;
        g2.drawString(r, getWidth() - g2.getFontMetrics().stringWidth(r) - 14, 24);

        if (countdown >= 0) drawCountdown(g2);
        if (endMessage != null) drawEnd(g2);
    }

    private void drawTrack(Graphics2D g2) {
        Path2D outer = track.buildOuterPath();
        Path2D inner = track.buildInnerPath();
        // herbe / fond piste
        g2.setColor(new Color(80, 170, 90));
        g2.fillRect(0, 0, getWidth(), getHeight());
        // asphalte
        g2.setColor(new Color(60, 60, 65));
        g2.fill(outer);
        g2.setColor(new Color(80, 170, 90));
        g2.fill(inner);
        // bordures rouge/blanc
        g2.setStroke(new BasicStroke(4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND,
                1f, new float[]{12f, 12f}, 0f));
        g2.setColor(Color.WHITE);
        g2.draw(outer); g2.draw(inner);
        g2.setStroke(new BasicStroke(4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND,
                1f, new float[]{12f, 12f}, 12f));
        g2.setColor(new Color(220, 40, 40));
        g2.draw(outer); g2.draw(inner);

        // Ligne d'arrivée (damier) au point start
        g2.setStroke(new BasicStroke(1f));
        var p = track.center.get(0);
        var p2 = track.center.get(5 % track.center.size());
        double dx = p2.x - p.x, dy = p2.y - p.y;
        double L = Math.hypot(dx, dy);
        if (L > 0) {
            double nx = -dy / L, ny = dx / L;
            for (int i = -3; i <= 3; i++) {
                int sx = (int) (p.x + nx * i * 8);
                int sy = (int) (p.y + ny * i * 8);
                g2.setColor(((i + 3) % 2 == 0) ? Color.WHITE : Color.BLACK);
                g2.fillRect(sx - 4, sy - 4, 8, 8);
            }
        }
    }

    /** Dessine une voiture stylisée (vue du dessus) avec couleur, capot, roues. */
    private void drawCar(Graphics2D g2, double x, double y, double a, Color body) {
        AffineTransform old = g2.getTransform();
        g2.translate(x, y);
        g2.rotate(a);

        int w = Constants.CAR_W, h = Constants.CAR_H;
        // ombre
        g2.setColor(new Color(0, 0, 0, 60));
        g2.fillRoundRect(-w / 2 + 2, -h / 2 + 2, w, h, 8, 8);
        // roues
        g2.setColor(Color.BLACK);
        g2.fillRect(-w / 2 + 2, -h / 2 - 3, 6, 4);
        g2.fillRect( w / 2 - 8, -h / 2 - 3, 6, 4);
        g2.fillRect(-w / 2 + 2,  h / 2 - 1, 6, 4);
        g2.fillRect( w / 2 - 8,  h / 2 - 1, 6, 4);
        // carrosserie
        g2.setColor(body);
        g2.fillRoundRect(-w / 2, -h / 2, w, h, 8, 8);
        // capot avant (plus clair)
        g2.setColor(body.brighter());
        g2.fillRoundRect(w / 2 - 10, -h / 2 + 2, 8, h - 4, 4, 4);
        // pare-brise
        g2.setColor(new Color(180, 220, 255, 220));
        g2.fillRoundRect(-2, -h / 2 + 3, 8, h - 6, 3, 3);
        // contour
        g2.setColor(body.darker().darker());
        g2.setStroke(new BasicStroke(1.5f));
        g2.drawRoundRect(-w / 2, -h / 2, w, h, 8, 8);

        g2.setTransform(old);
    }

    private void drawCountdown(Graphics2D g2) {
        String s = countdown == 0 ? "GO !" : String.valueOf(countdown);
        g2.setFont(new Font("SansSerif", Font.BOLD, 120));
        FontMetrics fm = g2.getFontMetrics();
        int sw = fm.stringWidth(s);
        int x = (getWidth() - sw) / 2;
        int y = (getHeight() + fm.getAscent()) / 2 - 20;
        g2.setColor(new Color(0, 0, 0, 160));
        g2.drawString(s, x + 4, y + 4);
        g2.setColor(countdown == 0 ? new Color(80, 230, 100) : Color.WHITE);
        g2.drawString(s, x, y);
    }

    private void drawEnd(Graphics2D g2) {
        g2.setColor(new Color(0, 0, 0, 180));
        g2.fillRect(0, 0, getWidth(), getHeight());
        g2.setColor(Color.WHITE);
        g2.setFont(new Font("SansSerif", Font.BOLD, 42));
        FontMetrics fm = g2.getFontMetrics();
        int sw = fm.stringWidth(endMessage);
        g2.drawString(endMessage, (getWidth() - sw) / 2, getHeight() / 2);
    }
}
