package reservation.server;

import reservation.db.ReservationDAO;
import reservation.db.ReservationException;
import reservation.db.SalleDAO;
import reservation.db.UtilisateurDAO;
import reservation.model.Reservation;
import reservation.model.Salle;
import reservation.model.Utilisateur;
import reservation.net.Request;
import reservation.net.Response;

import java.sql.SQLException;
import java.util.ArrayList;

public class ReservationService {

    private final UtilisateurDAO utilisateurDAO = new UtilisateurDAO();
    private final SalleDAO salleDAO = new SalleDAO();
    private final ReservationDAO reservationDAO = new ReservationDAO();

    public Utilisateur authentifier(String email, String motDePasse) throws SQLException {
        return utilisateurDAO.authentifier(email, motDePasse);
    }

    public Response traiter(Request requete, Utilisateur u) {
        try {
            switch (requete.getType()) {
                case LISTER_SALLES:
                    return Response.ok("Liste des salles", new ArrayList<>(salleDAO.lister()));
                case AJOUTER_SALLE:
                    exigerAdmin(u);
                    return Response.ok("Salle ajoutée", salleDAO.ajouter(verifierSalle((Salle) requete.getDonnees())));
                case MODIFIER_SALLE:
                    exigerAdmin(u);
                    return salleDAO.modifier(verifierSalle((Salle) requete.getDonnees()))
                            ? Response.ok("Salle modifiée", null) : Response.erreur("Salle introuvable");
                case SUPPRIMER_SALLE:
                    exigerAdmin(u);
                    return salleDAO.supprimer((Integer) requete.getDonnees())
                            ? Response.ok("Salle supprimée (et ses réservations)", null) : Response.erreur("Salle introuvable");
                case LISTER_RESERVATIONS:
                    return Response.ok("Liste des réservations", new ArrayList<>(u.estAdmin()
                            ? reservationDAO.lister() : reservationDAO.listerParUtilisateur(u.getId())));
                case AJOUTER_RESERVATION:
                    return ajouterReservation(u, (Reservation) requete.getDonnees());
                case MODIFIER_RESERVATION:
                    return modifierReservation(u, (Reservation) requete.getDonnees());
                case ANNULER_RESERVATION:
                    return annulerReservation(u, (Integer) requete.getDonnees());
                case SUPPRIMER_RESERVATION:
                    return supprimerReservation(u, (Integer) requete.getDonnees());
                case STATISTIQUES:
                    return Response.ok("Statistiques", reservationDAO.statistiques());
                default:
                    return Response.erreur("Requête inconnue : " + requete.getType());
            }
        } catch (ReservationException e) {
            return Response.erreur(e.getMessage());
        } catch (SQLException e) {
            return Response.erreur("Erreur de base de données : " + e.getMessage());
        }
    }

    private void exigerAdmin(Utilisateur u) throws ReservationException {
        if (!u.estAdmin()) {
            throw new ReservationException("Opération réservée à l'administrateur.");
        }
    }

    private Salle verifierSalle(Salle s) throws ReservationException {
        if (s.getNom() == null || s.getNom().trim().isEmpty() || s.getCapacite() <= 0) {
            throw new ReservationException("Nom obligatoire et capacité positive.");
        }
        return s;
    }

    private void verifierHoraires(Reservation r) throws ReservationException {
        if (r.getDate() == null || r.getHeureDebut() == null || r.getHeureFin() == null) {
            throw new ReservationException("Date et horaires obligatoires.");
        }
        if (!r.getHeureFin().isAfter(r.getHeureDebut())) {
            throw new ReservationException("L'heure de fin doit être après l'heure de début.");
        }
    }

    private Reservation verifierProprietaire(Utilisateur u, int id) throws SQLException, ReservationException {
        Reservation existante = reservationDAO.trouver(id);
        if (existante == null) {
            throw new ReservationException("Réservation introuvable.");
        }
        if (!u.estAdmin() && existante.getIdUtilisateur() != u.getId()) {
            throw new ReservationException("Vous ne pouvez agir que sur vos propres réservations.");
        }
        return existante;
    }

    public synchronized Response ajouterReservation(Utilisateur u, Reservation r) throws SQLException, ReservationException {
        verifierHoraires(r);
        if (!u.estAdmin()) {
            r.setIdUtilisateur(u.getId());
        }
        r.setStatut(Reservation.CONFIRMEE);
        Reservation creee = reservationDAO.ajouter(r);
        return Response.ok("Réservation n°" + creee.getId() + " confirmée", reservationDAO.trouver(creee.getId()));
    }

    public synchronized Response modifierReservation(Utilisateur u, Reservation r) throws SQLException, ReservationException {
        verifierHoraires(r);
        Reservation existante = verifierProprietaire(u, r.getId());
        r.setIdUtilisateur(existante.getIdUtilisateur());
        if (r.getStatut() == null) {
            r.setStatut(existante.getStatut());
        }
        reservationDAO.modifier(r);
        return Response.ok("Réservation n°" + r.getId() + " modifiée", reservationDAO.trouver(r.getId()));
    }

    public synchronized Response annulerReservation(Utilisateur u, int id) throws SQLException, ReservationException {
        verifierProprietaire(u, id);
        reservationDAO.annuler(id);
        return Response.ok("Réservation n°" + id + " annulée", null);
    }

    public synchronized Response supprimerReservation(Utilisateur u, int id) throws SQLException, ReservationException {
        verifierProprietaire(u, id);
        reservationDAO.supprimer(id);
        return Response.ok("Réservation n°" + id + " supprimée", null);
    }
}
