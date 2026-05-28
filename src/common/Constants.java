package common;

/** Constantes globales partagées entre client et serveur. */
public final class Constants {
    public static final int DEFAULT_PORT = 5555;
    public static final int PLAYERS_PER_RACE = 2;   // toujours 2 joueurs
    public static final int TOTAL_LAPS = 3;          // 3 tours
    public static final int TICK_MS = 30;            // ~33 FPS
    public static final int WORLD_W = 900;
    public static final int WORLD_H = 600;

    // Vitesse
    public static final double BASE_SPEED = 3.0;     // vitesse initiale (score=0)
    public static final double SPEED_PER_SCORE = 0.25;
    public static final double MAX_SPEED = 6.0;      // limite acceptable
    public static final double TURN_RATE = 0.06;     // rad/tick

    public static final int CAR_W = 28;
    public static final int CAR_H = 16;

    private Constants() {}
}
