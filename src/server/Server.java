package server;

import common.Constants;
import db.Database;

import java.io.*;
import java.net.*;
import java.security.SecureRandom;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Serveur principal. Accepte plusieurs clients et gère plusieurs courses simultanément.
 * Chaque client = un Thread (ClientHandler). Chaque course = un Thread (Race).
 */
public class Server {
    private static final Map<String, Race> races = new ConcurrentHashMap<>();
    private static final SecureRandom RND = new SecureRandom();
    private static int nextPlayerId = 1; // fallback si DB absente

    public static void main(String[] args) throws IOException {
        Database.init();
        int port = Constants.DEFAULT_PORT;
        try (ServerSocket ss = new ServerSocket(port)) {
            System.out.println("[Server] Démarré sur port " + port);
            while (true) {
                Socket s = ss.accept();
                System.out.println("[Server] Client connecté: " + s.getRemoteSocketAddress());
                new Thread(new ClientHandler(s)).start();
            }
        }
    }

    public static String generateCode() {
        String chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
        StringBuilder sb;
        do {
            sb = new StringBuilder();
            for (int i = 0; i < 6; i++) sb.append(chars.charAt(RND.nextInt(chars.length())));
        } while (races.containsKey(sb.toString()));
        return sb.toString();
    }

    public static void registerRace(Race r) { races.put(r.code, r); }
    public static Race getRace(String code) { return races.get(code); }
    public static void removeRace(String code) { races.remove(code); }
    public static synchronized int nextId() { return nextPlayerId++; }
}
