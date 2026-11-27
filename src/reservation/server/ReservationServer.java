package reservation.server;

import reservation.db.DatabaseConnection;
import reservation.model.Utilisateur;
import reservation.util.Journal;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.concurrent.atomic.AtomicInteger;

public class ReservationServer {

    public static final int PORT = 5000;
    private static final AtomicInteger CLIENTS = new AtomicInteger();

    static void clientConnecte(String adresse) {
        System.out.println("Client connecté " + adresse + " (" + CLIENTS.incrementAndGet() + " client(s) connecté(s))");
    }

    static void clientDeconnecte(String adresse, Utilisateur u) {
        System.out.println("Client déconnecté " + adresse + (u == null ? "" : " [" + u.getEmail() + "]")
                + " (" + CLIENTS.decrementAndGet() + " client(s) connecté(s))");
    }

    public static void main(String[] args) throws IOException {
        try (Connection test = DatabaseConnection.getConnection()) {
            System.out.println("Base de données OK : " + test.getMetaData().getDatabaseProductName());
        } catch (SQLException e) {
            System.out.println("Base inaccessible : " + e.getMessage());
            System.out.println("Lance MySQL (XAMPP / WAMP), exécute sql/ReservationDB.sql et vérifie DatabaseConnection.");
            return;
        }
        ReservationService service = new ReservationService();
        try (ServerSocket serveur = new ServerSocket(PORT)) {
            System.out.println("ReservationServer en écoute sur le port " + PORT);
            Journal.log("serveur", "DEMARRAGE", "port " + PORT);
            int numero = 0;
            while (true) {
                Socket socket = serveur.accept();
                Thread thread = new Thread(new ClientHandler(socket, service), "client-" + (++numero));
                thread.start();
            }
        }
    }
}
