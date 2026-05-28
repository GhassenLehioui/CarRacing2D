package server;

import db.Database;

import java.io.*;
import java.net.Socket;

/** Gère un client : authentification, création/jonction de course, transmission des inputs. */
public class ClientHandler implements Runnable {
    private final Socket socket;
    private BufferedReader in;
    private PrintWriter out;

    public int playerId = -1;
    public String playerName = "?";
    public int score = 0;
    public Race currentRace;

    public ClientHandler(Socket s) { this.socket = s; }

    public synchronized void send(String msg) {
        if (out != null) out.println(msg);
    }

    @Override
    public void run() {
        try {
            in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
            out = new PrintWriter(new OutputStreamWriter(socket.getOutputStream()), true);
            String line;
            while ((line = in.readLine()) != null) handle(line);
        } catch (IOException e) {
            // déconnexion
        } finally {
            cleanup();
        }
    }

    private void handle(String line) {
        String[] p = line.split("\\|", -1);
        String cmd = p[0];
        try {
            switch (cmd) {
                case "C_SIGNUP": {
                    if (p.length < 4) { send("S_AUTH_ERR|Champs manquants"); return; }
                    String nom = p[1].trim(), prenom = p[2].trim(), pwd = p[3];
                    if (nom.isEmpty() || pwd.length() < 3) {
                        send("S_AUTH_ERR|Nom requis et mot de passe >= 3 caracteres"); return;
                    }
                    int id = Database.signup(nom, prenom, pwd);
                    if (id < 0) { send("S_AUTH_ERR|Nom deja utilise"); return; }
                    playerId = id; playerName = nom; score = 0;
                    send("S_AUTH_OK|" + id + "|" + nom + "|0");
                    break;
                }
                case "C_LOGIN": {
                    if (p.length < 3) { send("S_AUTH_ERR|Champs manquants"); return; }
                    int[] r = Database.login(p[1].trim(), p[2]);
                    if (r == null) { send("S_AUTH_ERR|Identifiants invalides"); return; }
                    playerId = r[0]; playerName = p[1].trim(); score = r[1];
                    send("S_AUTH_OK|" + playerId + "|" + playerName + "|" + score);
                    break;
                }
                case "C_CREATE": {
                    if (playerId < 0 || currentRace != null) return;
                    String name = p[1];
                    int trackId = Integer.parseInt(p[2]);
                    String code = Server.generateCode();
                    Race r = new Race(code, name, trackId, this);
                    Server.registerRace(r);
                    Database.insertCourse(code, name, playerId);
                    currentRace = r;
                    send("S_CREATED|" + code + "|" + name + "|" + trackId);
                    r.broadcastLobby();
                    break;
                }
                case "C_JOIN": {
                    if (playerId < 0 || currentRace != null) return;
                    String code = p[1].trim().toUpperCase();
                    Race r = Server.getRace(code);
                    if (r == null) { send("S_JOIN_ERR|Code invalide"); return; }
                    if (r.host == this) { send("S_JOIN_ERR|Vous êtes déjà l'hôte"); return; }
                    if (!r.addGuest(this)) { send("S_JOIN_ERR|Course pleine"); return; }
                    currentRace = r;
                    send("S_JOINED|" + r.code + "|" + r.name + "|" + r.trackId + "|" + r.host.playerName);
                    r.broadcastLobby();
                    break;
                }
                case "C_READY": {
                    if (currentRace != null && currentRace.guest == this && !currentRace.started) {
                        currentRace.guestReady = true;
                        currentRace.broadcastLobby();
                    }
                    break;
                }
                case "C_START":
                case "C_PLAY_AGAIN": {
                    if (currentRace != null && currentRace.host == this
                            && currentRace.guest != null && currentRace.guestReady
                            && !currentRace.started) {
                        currentRace.start();
                    }
                    break;
                }
                case "C_INPUT": {
                    if (currentRace != null && currentRace.started && !currentRace.finished) {
                        boolean l = "1".equals(p[1]);
                        boolean r = "1".equals(p[2]);
                        currentRace.setInput(playerId, l, r);
                    }
                    break;
                }
                case "C_LEAVE": {
                    leaveRace();
                    break;
                }
                case "C_QUIT": {
                    cleanup();
                    return;
                }
            }
        } catch (Exception e) {
            send("S_INFO|Erreur: " + e.getMessage());
        }
    }

    /** Le joueur quitte la room. Si hôte -> destruction. Si invité -> libère le slot. */
    private void leaveRace() {
        if (currentRace == null) return;
        Race r = currentRace;
        currentRace = null;
        if (r.host == this) {
            // Hôte part -> destruction de la room
            r.destroy();
            Server.removeRace(r.code);
        } else if (r.guest == this) {
            // Invité part -> la room reste, slot libéré
            r.removeGuest();
        }
    }

    private void cleanup() {
        leaveRace();
        try { socket.close(); } catch (IOException ignored) {}
        System.out.println("[Server] Client déconnecté: " + playerName);
    }
}
