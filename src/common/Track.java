package common;

import java.awt.geom.Path2D;
import java.awt.geom.Point2D;
import java.util.ArrayList;
import java.util.List;

/**
 * Représente une piste de course définie par une ligne médiane (centerline)
 * et une demi-largeur. La piste est l'anneau entre la bordure intérieure et extérieure.
 *
 * 3 modèles disponibles (id 1,2,3) inspirés de "1234 Player Games - Racing".
 *
 * Méthodes utilisées par le serveur (collision/dépassement) ET par le client (rendu).
 */
public class Track {
    public final int id;
    public final String name;
    public final List<Point2D.Double> center; // points de la ligne médiane (boucle fermée)
    public final double halfWidth;            // demi-largeur de la piste
    public final Point2D.Double startPos;     // position de départ
    public final double startAngle;           // direction de départ (rad)
    public final int finishIndex;             // index de la ligne d'arrivée sur la centerline

    private Track(int id, String name, List<Point2D.Double> center, double halfWidth,
                  Point2D.Double startPos, double startAngle, int finishIndex) {
        this.id = id;
        this.name = name;
        this.center = center;
        this.halfWidth = halfWidth;
        this.startPos = startPos;
        this.startAngle = startAngle;
        this.finishIndex = finishIndex;
    }

    public static Track get(int id) {
        switch (id) {
            case 1: return buildOval();
            case 2: return buildFigure8();
            case 3: return buildSnake();
            default: return buildOval();
        }
    }

    /** Piste 1: ovale stylisé avec deux longues lignes droites. */
    private static Track buildOval() {
        List<Point2D.Double> pts = new ArrayList<>();
        double cx = 450, cy = 300, rx = 320, ry = 200;
        for (int i = 0; i < 120; i++) {
            double t = 2 * Math.PI * i / 120.0;
            pts.add(new Point2D.Double(cx + rx * Math.cos(t), cy + ry * Math.sin(t)));
        }
        return new Track(1, "Ovale Classique", pts, 55, new Point2D.Double(cx + rx, cy + 20), -Math.PI / 2, 0);
    }

    /** Piste 2: tracé en forme de "U" / serpent (inspiré de l'image fournie). */
    private static Track buildFigure8() {
        List<Point2D.Double> pts = new ArrayList<>();
        // Tracé sinueux avec virages en épingle
        double[][] waypoints = {
                {150, 480}, {300, 480}, {500, 480}, {700, 480}, {780, 420},
                {780, 320}, {700, 280}, {550, 280}, {400, 280}, {300, 280},
                {220, 240}, {220, 160}, {300, 120}, {500, 120}, {700, 120},
                {780, 180}, {780, 80}, {600, 60}, {300, 60}, {130, 80},
                {80, 160}, {80, 280}, {130, 380}, {100, 480}
        };
        for (int i = 0; i < waypoints.length; i++) {
            Point2D.Double a = new Point2D.Double(waypoints[i][0], waypoints[i][1]);
            Point2D.Double b = new Point2D.Double(waypoints[(i + 1) % waypoints.length][0],
                    waypoints[(i + 1) % waypoints.length][1]);
            int steps = 8;
            for (int s = 0; s < steps; s++) {
                double t = s / (double) steps;
                pts.add(new Point2D.Double(a.x + (b.x - a.x) * t, a.y + (b.y - a.y) * t));
            }
        }
        return new Track(2, "Serpent", pts, 45, new Point2D.Double(150, 500), 0, 0);
    }

    /** Piste 3: forme de huit étiré. */
    private static Track buildSnake() {
        List<Point2D.Double> pts = new ArrayList<>();
        double cx = 450, cy = 300;
        for (int i = 0; i < 200; i++) {
            double t = 2 * Math.PI * i / 200.0;
            // lemniscate-like
            double x = cx + 320 * Math.sin(t);
            double y = cy + 180 * Math.sin(t) * Math.cos(t);
            pts.add(new Point2D.Double(x, y));
        }
        return new Track(3, "Huit Infini", pts, 50, new Point2D.Double(cx, cy + 10), 0, 0);
    }

    /** Distance d'un point à la centerline (minimale). Renvoie aussi l'index du segment le plus proche. */
    public double[] distanceToCenter(double x, double y) {
        double best = Double.MAX_VALUE;
        int bestIdx = 0;
        for (int i = 0; i < center.size(); i++) {
            Point2D.Double p = center.get(i);
            double dx = p.x - x, dy = p.y - y;
            double d = dx * dx + dy * dy;
            if (d < best) { best = d; bestIdx = i; }
        }
        return new double[]{Math.sqrt(best), bestIdx};
    }

    /** True si le point (x,y) est à l'intérieur de la zone de piste (tolérance). */
    public boolean isOnTrack(double x, double y) {
        return distanceToCenter(x, y)[0] <= halfWidth;
    }

    /** Construit le contour intérieur et extérieur (utilisé pour le rendu). */
    public Path2D.Double buildOuterPath() { return buildOffsetPath(halfWidth); }
    public Path2D.Double buildInnerPath() { return buildOffsetPath(-halfWidth); }

    private Path2D.Double buildOffsetPath(double offset) {
        Path2D.Double path = new Path2D.Double();
        int n = center.size();
        for (int i = 0; i < n; i++) {
            Point2D.Double p = center.get(i);
            Point2D.Double prev = center.get((i - 1 + n) % n);
            Point2D.Double next = center.get((i + 1) % n);
            double tx = next.x - prev.x, ty = next.y - prev.y;
            double len = Math.hypot(tx, ty);
            if (len == 0) continue;
            double nx = -ty / len, ny = tx / len;
            double ox = p.x + nx * offset, oy = p.y + ny * offset;
            if (i == 0) path.moveTo(ox, oy); else path.lineTo(ox, oy);
        }
        path.closePath();
        return path;
    }
}
