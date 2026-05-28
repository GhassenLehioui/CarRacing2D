package server;

import common.Constants;
import common.Track;

/** Voiture côté serveur (physique, position, tour). */
public class Car {
    public double x, y;
    public double angle;       // radians
    public int lap = 0;
    public int lastIdx = 0;
    public boolean leftKey, rightKey;
    public final int playerId;
    public final String name;
    public double maxSpeed;    // dépend du score

    public Car(int playerId, String name, double startX, double startY, double startAngle, double maxSpeed) {
        this.playerId = playerId;
        this.name = name;
        this.x = startX;
        this.y = startY;
        this.angle = startAngle;
        this.maxSpeed = maxSpeed;
    }

    /**
     * Mise à jour physique. Si un mur est touché, on glisse le long
     * (au lieu de bloquer entièrement) — correction du bug précédent.
     */
    public void update(Track track) {
        if (leftKey)  angle -= Constants.TURN_RATE;
        if (rightKey) angle += Constants.TURN_RATE;

        double speed = maxSpeed;
        double nx = x + Math.cos(angle) * speed;
        double ny = y + Math.sin(angle) * speed;

        if (track.isOnTrack(nx, ny)) {
            x = nx; y = ny;
        } else {
            // Glisse: on essaie le mouvement axe par axe
            if (track.isOnTrack(nx, y)) { x = nx; }
            else if (track.isOnTrack(x, ny)) { y = ny; }
            else {
                // Repousse vers le centre + ralentissement (pas de blocage total)
                double[] d = track.distanceToCenter(x, y);
                int idx = (int) d[1];
                var c = track.center.get(idx);
                double dx = c.x - x, dy = c.y - y;
                double L = Math.hypot(dx, dy);
                if (L > 0) {
                    x += dx / L * 1.0;
                    y += dy / L * 1.0;
                }
            }
        }

        // Détection de tour: passage proche du segment 0 dans le sens de la course
        double[] d = track.distanceToCenter(x, y);
        int idx = (int) d[1];
        int n = track.center.size();
        // Si on franchit l'index 0 dans le sens montant
        if (lastIdx > n - 10 && idx < 10) {
            lap++;
        }
        lastIdx = idx;
    }
}
