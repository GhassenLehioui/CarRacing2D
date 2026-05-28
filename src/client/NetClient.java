package client;

import java.io.*;
import java.net.Socket;
import java.util.function.Consumer;

/** Connexion socket TCP au serveur. Lit en arrière-plan, envoie via send(). */
public class NetClient {
    private Socket socket;
    private BufferedReader in;
    private PrintWriter out;
    private final Consumer<String> onMessage;
    private volatile boolean running;

    public NetClient(Consumer<String> onMessage) { this.onMessage = onMessage; }

    public void connect(String host, int port) throws IOException {
        socket = new Socket(host, port);
        in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
        out = new PrintWriter(new OutputStreamWriter(socket.getOutputStream()), true);
        running = true;
        Thread t = new Thread(() -> {
            try {
                String line;
                while (running && (line = in.readLine()) != null) onMessage.accept(line);
            } catch (IOException ignored) {
            } finally { running = false; }
        }, "Net-Reader");
        t.setDaemon(true);
        t.start();
    }

    public void send(String msg) { if (out != null) out.println(msg); }

    public void close() {
        running = false;
        try { if (socket != null) socket.close(); } catch (IOException ignored) {}
    }
}
