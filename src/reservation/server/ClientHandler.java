package reservation.server;

import reservation.model.Utilisateur;
import reservation.net.Request;
import reservation.net.Response;
import reservation.net.TypeRequete;
import reservation.util.Journal;

import java.io.EOFException;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.Socket;
import java.net.SocketException;
import java.sql.SQLException;

public class ClientHandler implements Runnable {

    private final Socket socket;
    private final ReservationService service;
    private Utilisateur utilisateur;

    public ClientHandler(Socket socket, ReservationService service) {
        this.socket = socket;
        this.service = service;
    }

    private String nomCourant() {
        return utilisateur == null ? "anonyme@" + socket.getInetAddress().getHostAddress() : utilisateur.getEmail();
    }

    @Override
    public void run() {
        String client = socket.getRemoteSocketAddress().toString();
        ReservationServer.clientConnecte(client);
        try (Socket s = socket) {
            ObjectOutputStream out = new ObjectOutputStream(s.getOutputStream());
            out.flush();
            ObjectInputStream in = new ObjectInputStream(s.getInputStream());
            while (true) {
                Request requete = (Request) in.readObject();
                Response reponse = traiter(requete);
                Journal.log(nomCourant(), requete.getType().name(), (reponse.isSucces() ? "SUCCES" : "ECHEC") + " - " + reponse.getMessage());
                out.writeObject(reponse);
                out.flush();
                out.reset();
                if (requete.getType() == TypeRequete.LOGOUT) {
                    break;
                }
            }
        } catch (EOFException | SocketException e) {
            Journal.log(nomCourant(), "DECONNEXION", "connexion fermée par le client");
        } catch (IOException | ClassNotFoundException e) {
            Journal.log(nomCourant(), "ERREUR", e.getMessage());
        } finally {
            ReservationServer.clientDeconnecte(client, utilisateur);
        }
    }

    private Response traiter(Request requete) {
        if (requete.getType() == TypeRequete.LOGIN) {
            String[] identifiants = (String[]) requete.getDonnees();
            try {
                Utilisateur u = service.authentifier(identifiants[0], identifiants[1]);
                if (u == null) {
                    Journal.log(identifiants[0], "LOGIN", "ECHEC - identifiants incorrects");
                    return Response.erreur("Email ou mot de passe incorrect.");
                }
                utilisateur = u;
                return Response.ok("Bienvenue " + u.getNom(), u);
            } catch (SQLException e) {
                return Response.erreur("Erreur de base de données : " + e.getMessage());
            }
        }
        if (requete.getType() == TypeRequete.LOGOUT) {
            return Response.ok("Au revoir", null);
        }
        if (utilisateur == null) {
            return Response.erreur("Vous devez d'abord vous authentifier.");
        }
        return service.traiter(requete, utilisateur);
    }
}
