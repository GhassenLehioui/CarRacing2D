package db;

import java.sql.*;

/**
 * Gestion de la base MySQL (XAMPP).
 *
 * Tables :
 *   joueur(id, nom, prenom, password, score)
 *   course(code, nom, creator_id)
 *
 * Pré-requis :
 *   - XAMPP démarré (Apache + MySQL)
 *   - Base "carracing" importée via phpMyAdmin (voir sql/racing.sql)
 *
 * Paramètres de connexion modifiables ci-dessous (URL/USER/PASS)
 * ou via les variables d'environnement DB_URL / DB_USER / DB_PASS.
 */
public class Database {

    // ----- Paramètres par défaut XAMPP -----
    private static final String DEFAULT_URL =
            "jdbc:mysql://localhost:3306/carracing"
          + "?useSSL=false&allowPublicKeyRetrieval=true"
          + "&serverTimezone=UTC&characterEncoding=utf8";
    private static final String DEFAULT_USER = "root";
    private static final String DEFAULT_PASS = ""; // mot de passe root XAMPP : vide par défaut

    private static String url  = getEnv("DB_URL",  DEFAULT_URL);
    private static String user = getEnv("DB_USER", DEFAULT_USER);
    private static String pass = getEnv("DB_PASS", DEFAULT_PASS);

    private static Connection conn;

    private static String getEnv(String k, String def) {
        String v = System.getenv(k);
        return (v == null || v.isEmpty()) ? def : v;
    }

    public static synchronized void init() {
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
            conn = DriverManager.getConnection(url, user, pass);

            // Sécurité : on s'assure que les tables existent (au cas où l'utilisateur
            // n'aurait pas encore importé racing.sql).
            try (Statement st = conn.createStatement()) {
                st.execute(
                    "CREATE TABLE IF NOT EXISTS joueur (" +
                    "  id INT AUTO_INCREMENT PRIMARY KEY," +
                    "  nom VARCHAR(50) NOT NULL UNIQUE," +
                    "  prenom VARCHAR(50)," +
                    "  password VARCHAR(100) NOT NULL," +
                    "  score INT NOT NULL DEFAULT 0" +
                    ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4");

                st.execute(
                    "CREATE TABLE IF NOT EXISTS course (" +
                    "  code VARCHAR(10) PRIMARY KEY," +
                    "  nom VARCHAR(100) NOT NULL," +
                    "  creator_id INT NOT NULL," +
                    "  CONSTRAINT fk_course_creator FOREIGN KEY (creator_id)" +
                    "      REFERENCES joueur(id) ON DELETE CASCADE" +
                    ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4");

                // On vide les courses au démarrage (rooms = temporaires)
                st.execute("DELETE FROM course");
            }
            System.out.println("[DB] Connectée à MySQL : " + url);
        } catch (Exception e) {
            throw new RuntimeException(
                "Erreur d'initialisation de la base MySQL.\n" +
                "Vérifiez que XAMPP (MySQL) est démarré et que la base 'carracing' existe.\n" +
                "Détail : " + e.getMessage(), e);
        }
    }

    /** Crée un compte. Retourne id, ou -1 si nom déjà pris. */
    public static synchronized int signup(String nom, String prenom, String password) {
        try (PreparedStatement ps = conn.prepareStatement(
                "INSERT INTO joueur(nom,prenom,password,score) VALUES(?,?,?,0)",
                Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, nom);
            ps.setString(2, prenom);
            ps.setString(3, password);
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) return rs.getInt(1);
            }
        } catch (SQLException e) {
            System.err.println("[DB] signup échec pour '" + nom + "' : " + e.getMessage());
            return -1; // nom déjà pris (violation UNIQUE) ou autre erreur
        }
        return -1;
    }

    /** Renvoie int[]{id,score} si OK, sinon null. */
    public static synchronized int[] login(String nom, String password) {
        try (PreparedStatement ps = conn.prepareStatement(
                "SELECT id,score FROM joueur WHERE nom=? AND password=?")) {
            ps.setString(1, nom);
            ps.setString(2, password);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return new int[]{rs.getInt(1), rs.getInt(2)};
            }
        } catch (SQLException e) { e.printStackTrace(); }
        return null;
    }

    public static synchronized void updateScore(int playerId, int newScore) {
        if (newScore < 0) newScore = 0;
        try (PreparedStatement ps = conn.prepareStatement(
                "UPDATE joueur SET score=? WHERE id=?")) {
            ps.setInt(1, newScore);
            ps.setInt(2, playerId);
            ps.executeUpdate();
        } catch (SQLException e) { e.printStackTrace(); }
    }

    public static synchronized int getScore(int playerId) {
        try (PreparedStatement ps = conn.prepareStatement(
                "SELECT score FROM joueur WHERE id=?")) {
            ps.setInt(1, playerId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getInt(1);
            }
        } catch (SQLException e) { e.printStackTrace(); }
        return 0;
    }

    public static synchronized void insertCourse(String code, String nom, int creatorId) {
        try (PreparedStatement ps = conn.prepareStatement(
                "INSERT INTO course(code,nom,creator_id) VALUES(?,?,?)")) {
            ps.setString(1, code);
            ps.setString(2, nom);
            ps.setInt(3, creatorId);
            ps.executeUpdate();
        } catch (SQLException e) { e.printStackTrace(); }
    }

    public static synchronized void deleteCourse(String code) {
        try (PreparedStatement ps = conn.prepareStatement(
                "DELETE FROM course WHERE code=?")) {
            ps.setString(1, code);
            ps.executeUpdate();
        } catch (SQLException e) { e.printStackTrace(); }
    }
}
