package server;

import common.Constants;
import common.Track;
import db.Database;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Représente une course (room) PERSISTANTE côté serveur.
 *
 * Une room reste vivante tant que l'hôte est présent. Plusieurs manches
 * peuvent être jouées d'affilée :
 *   - Après chaque fin de manche, l'état est remis à zéro (resetForNewMatch).
 *   - L'hôte peut relancer via C_PLAY_AGAIN.
 *   - Si l'invité quitte, la room reste ouverte pour un nouvel invité.
 *   - Si l'hôte quitte, la room est détruite et l'invité est notifié.
 */
public class Race implements Runnable {
    public final String code;
    public final String name;
    public final int trackId;
    public final Track track;
    public final ClientHandler host;

    public volatile ClientHandler guest;
    public volatile boolean guestReady = false;
    public volatile boolean started = false;
    public volatile boolean finished = false;

    private final List<Car> cars = new ArrayList<>();
    private Thread loopThread;

    public Race(String code, String name, int trackId, ClientHandler host) {
        this.code = code;
        this.name = name;
        this.trackId = trackId;
        this.track = Track.get(trackId);
        this.host = host;
    }

    public synchronized boolean addGuest(ClientHandler g) {
        if (guest != null) return false;
        guest = g;
        guestReady = false;
        return true;
    }

    /** Appelé quand l'invité quitte : le slot se libère, la room reste. */
    public synchronized void removeGuest() {
        guest = null;
        guestReady = false;
        started = false;
        finished = false;
        cars.clear();
        if (loopThread != null) { loopThread.interrupt(); loopThread = null; }
        // Notifier l'hôte
        if (host != null) {
            host.send("S_INFO|L'invité a quitté la course. En attente d'un nouvel invité...");
            host.send("S_LOBBY|" + host.playerName + "|-|0");
        }
    }

    public synchronized void broadcastLobby() {
        String guestName = guest == null ? "-" : guest.playerName;
        String msg = "S_LOBBY|" + host.playerName + "|" + guestName + "|" + (guestReady ? 1 : 0);
        if (host != null) host.send(msg);
        if (guest != null) guest.send(msg);
    }

    /** Démarre une manche. */
    public synchronized void start() {
        if (started || guest == null) return;
        started = true;
        finished = false;
        loopThread = new Thread(this, "Race-" + code);
        loopThread.start();
    }

    /** Réinitialise pour permettre une nouvelle manche dans la MÊME room. */
    public synchronized void resetForNewMatch() {
        started = false;
        finished = false;
        guestReady = false;
        cars.clear();
    }

    private void initCars() {
        double sx = track.startPos.x, sy = track.startPos.y;
        double sa = track.startAngle;
        double nx = -Math.sin(sa) * 18, ny = Math.cos(sa) * 18;
        Car c1 = new Car(host.playerId, host.playerName, sx + nx, sy + ny, sa, speedFor(host.score));
        Car c2 = new Car(guest.playerId, guest.playerName, sx - nx, sy - ny, sa, speedFor(guest.score));
        cars.add(c1); cars.add(c2);
    }

    private double speedFor(int score) {
        double s = Constants.BASE_SPEED + Constants.SPEED_PER_SCORE * Math.max(0, score);
        return Math.min(s, Constants.MAX_SPEED);
    }

    public void setInput(int playerId, boolean left, boolean right) {
        for (Car c : cars) if (c.playerId == playerId) { c.leftKey = left; c.rightKey = right; }
    }

    @Override
    public void run() {
        try {
            initCars();
            // Compte à rebours 3..2..1..GO
            for (int n = 3; n >= 0; n--) {
                if (guest == null) return;
                String msg = "S_COUNTDOWN|" + n;
                host.send(msg); guest.send(msg);
                Thread.sleep(1000);
            }
            while (!finished) {
                if (guest == null) return; // invité parti pendant la course
                long t0 = System.currentTimeMillis();
                for (Car c : cars) c.update(track);

                Car winner = null;
                for (Car c : cars) if (c.lap >= Constants.TOTAL_LAPS) { winner = c; break; }

                Car a = cars.get(0), b = cars.get(1);
                String state = String.format(Locale.US,
                        "S_STATE|%d|%d|%d|%.2f|%.2f|%.3f|%.2f|%.2f|%.3f|%s|%s",
                        trackId, a.lap, b.lap, a.x, a.y, a.angle, b.x, b.y, b.angle, a.name, b.name);
                host.send(state); guest.send(state);

                if (winner != null) { finishRace(winner); break; }
                long elapsed = System.currentTimeMillis() - t0;
                long sleep = Constants.TICK_MS - elapsed;
                if (sleep > 0) Thread.sleep(sleep);
            }
        } catch (InterruptedException ignored) {
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void finishRace(Car winner) {
        finished = true;
        Car loser = cars.get(0) == winner ? cars.get(1) : cars.get(0);
        int wScore = Math.max(0, scoreOf(winner.playerId) + 1);
        int lScore = Math.max(0, scoreOf(loser.playerId) - 1);
        Database.updateScore(winner.playerId, wScore);
        Database.updateScore(loser.playerId, lScore);
        if (winner.playerId == host.playerId) host.score = wScore; else host.score = lScore;
        if (guest != null) {
            if (winner.playerId == guest.playerId) guest.score = wScore; else guest.score = lScore;
        }

        String end = "S_END|" + winner.name + "|" + host.score + "|" + (guest == null ? 0 : guest.score);
        host.send(end);
        if (guest != null) guest.send(end);

        // ROOM CONSERVÉE : reset interne, on attend C_PLAY_AGAIN
        resetForNewMatch();
        // Re-broadcast l'état de la room (guestReady = false)
        broadcastLobby();
    }

    private int scoreOf(int pid) { return Database.getScore(pid); }

    /** Destruction définitive (hôte parti ou /quit). */
    public synchronized void destroy() {
        finished = true;
        if (loopThread != null) loopThread.interrupt();
        if (guest != null) {
            guest.send("S_HOST_LEFT|L'hôte a quitté la course.");
            guest.currentRace = null;
        }
        Database.deleteCourse(code);
    }
}
