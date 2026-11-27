package reservation.client;

import reservation.net.Request;
import reservation.net.Response;

import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.Socket;

public class ReservationClient implements AutoCloseable {

    public static final int PORT = 5000;

    private final Socket socket;
    private final ObjectOutputStream out;
    private final ObjectInputStream in;

    public ReservationClient(String hote, int port) throws IOException {
        socket = new Socket(hote, port);
        socket.setSoTimeout(15000);
        out = new ObjectOutputStream(socket.getOutputStream());
        out.flush();
        in = new ObjectInputStream(socket.getInputStream());
    }

    public synchronized Response envoyer(Request requete) throws IOException {
        try {
            out.writeObject(requete);
            out.flush();
            out.reset();
            return (Response) in.readObject();
        } catch (ClassNotFoundException e) {
            throw new IOException("Réponse illisible du serveur", e);
        }
    }

    @Override
    public void close() {
        try {
            socket.close();
        } catch (IOException ignored) {
        }
    }
}
