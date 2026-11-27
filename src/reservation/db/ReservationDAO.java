package reservation.db;

import reservation.model.Reservation;
import reservation.model.Statistiques;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class ReservationDAO {

    private static final String SELECT = "SELECT r.*, u.nom AS nomUtilisateur, s.nom AS nomSalle FROM Reservation r "
            + "JOIN Utilisateur u ON r.idUtilisateur = u.id JOIN Salle s ON r.idSalle = s.id ";

    private Reservation lire(ResultSet rs) throws SQLException {
        Reservation r = new Reservation(rs.getInt("idUtilisateur"), rs.getInt("idSalle"), rs.getDate("date").toLocalDate(),
                rs.getTime("heureDebut").toLocalTime(), rs.getTime("heureFin").toLocalTime(), rs.getString("motif"));
        r.setId(rs.getInt("id"));
        r.setStatut(rs.getString("statut"));
        r.setNomUtilisateur(rs.getString("nomUtilisateur"));
        r.setNomSalle(rs.getString("nomSalle"));
        return r;
    }

    private List<Reservation> requete(String sql, Integer parametre) throws SQLException {
        List<Reservation> liste = new ArrayList<>();
        try (Connection c = DatabaseConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            if (parametre != null) {
                ps.setInt(1, parametre);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    liste.add(lire(rs));
                }
            }
        }
        return liste;
    }

    public List<Reservation> lister() throws SQLException {
        return requete(SELECT + "ORDER BY r.date DESC, r.heureDebut", null);
    }

    public List<Reservation> listerParUtilisateur(int idUtilisateur) throws SQLException {
        return requete(SELECT + "WHERE r.idUtilisateur = ? ORDER BY r.date DESC, r.heureDebut", idUtilisateur);
    }

    public Reservation trouver(int id) throws SQLException {
        List<Reservation> liste = requete(SELECT + "WHERE r.id = ?", id);
        return liste.isEmpty() ? null : liste.get(0);
    }

    private void verifierDisponibilite(Connection c, Reservation r) throws SQLException, ReservationException {
        try (PreparedStatement verrou = c.prepareStatement("SELECT disponible FROM Salle WHERE id = ? FOR UPDATE")) {
            verrou.setInt(1, r.getIdSalle());
            try (ResultSet rs = verrou.executeQuery()) {
                if (!rs.next()) {
                    throw new ReservationException("Cette salle n'existe pas.");
                }
                if (!rs.getBoolean("disponible")) {
                    throw new ReservationException("Cette salle est indisponible.");
                }
            }
        }
        String sql = "SELECT COUNT(*) FROM Reservation WHERE idSalle = ? AND date = ? AND statut <> ? AND id <> ? "
                + "AND heureDebut < ? AND heureFin > ? FOR UPDATE";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, r.getIdSalle());
            ps.setDate(2, Date.valueOf(r.getDate()));
            ps.setString(3, Reservation.ANNULEE);
            ps.setInt(4, r.getId());
            ps.setTime(5, Time.valueOf(r.getHeureFin()));
            ps.setTime(6, Time.valueOf(r.getHeureDebut()));
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                if (rs.getInt(1) > 0) {
                    throw new ReservationException("Salle indisponible : elle est déjà réservée sur ce créneau.");
                }
            }
        }
    }

    private void remplir(PreparedStatement ps, Reservation r) throws SQLException {
        ps.setInt(1, r.getIdUtilisateur());
        ps.setInt(2, r.getIdSalle());
        ps.setDate(3, Date.valueOf(r.getDate()));
        ps.setTime(4, Time.valueOf(r.getHeureDebut()));
        ps.setTime(5, Time.valueOf(r.getHeureFin()));
        ps.setString(6, r.getMotif());
        ps.setString(7, r.getStatut());
    }

    public Reservation ajouter(Reservation r) throws SQLException, ReservationException {
        try (Connection c = DatabaseConnection.getConnection()) {
            c.setAutoCommit(false);
            try {
                verifierDisponibilite(c, r);
                String sql = "INSERT INTO Reservation (idUtilisateur, idSalle, date, heureDebut, heureFin, motif, statut) "
                        + "VALUES (?, ?, ?, ?, ?, ?, ?)";
                try (PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
                    remplir(ps, r);
                    ps.executeUpdate();
                    try (ResultSet cles = ps.getGeneratedKeys()) {
                        if (cles.next()) {
                            r.setId(cles.getInt(1));
                        }
                    }
                }
                c.commit();
                return r;
            } catch (SQLException | ReservationException e) {
                c.rollback();
                throw e;
            }
        }
    }

    public Reservation modifier(Reservation r) throws SQLException, ReservationException {
        try (Connection c = DatabaseConnection.getConnection()) {
            c.setAutoCommit(false);
            try {
                if (!Reservation.ANNULEE.equals(r.getStatut())) {
                    verifierDisponibilite(c, r);
                }
                String sql = "UPDATE Reservation SET idUtilisateur = ?, idSalle = ?, date = ?, heureDebut = ?, heureFin = ?, "
                        + "motif = ?, statut = ? WHERE id = ?";
                try (PreparedStatement ps = c.prepareStatement(sql)) {
                    remplir(ps, r);
                    ps.setInt(8, r.getId());
                    if (ps.executeUpdate() != 1) {
                        throw new ReservationException("Réservation introuvable.");
                    }
                }
                c.commit();
                return r;
            } catch (SQLException | ReservationException e) {
                c.rollback();
                throw e;
            }
        }
    }

    public boolean annuler(int id) throws SQLException {
        try (Connection c = DatabaseConnection.getConnection();
             PreparedStatement ps = c.prepareStatement("UPDATE Reservation SET statut = ? WHERE id = ?")) {
            ps.setString(1, Reservation.ANNULEE);
            ps.setInt(2, id);
            return ps.executeUpdate() == 1;
        }
    }

    public boolean supprimer(int id) throws SQLException {
        try (Connection c = DatabaseConnection.getConnection();
             PreparedStatement ps = c.prepareStatement("DELETE FROM Reservation WHERE id = ?")) {
            ps.setInt(1, id);
            return ps.executeUpdate() == 1;
        }
    }

    private int compter(Statement st, String sql) throws SQLException {
        try (ResultSet rs = st.executeQuery(sql)) {
            rs.next();
            return rs.getInt(1);
        }
    }

    public Statistiques statistiques() throws SQLException {
        Statistiques s = new Statistiques();
        try (Connection c = DatabaseConnection.getConnection();
             Statement st = c.createStatement()) {
            s.setNbSalles(compter(st, "SELECT COUNT(*) FROM Salle"));
            s.setNbSallesDisponibles(compter(st, "SELECT COUNT(*) FROM Salle WHERE disponible = TRUE"));
            s.setNbReservations(compter(st, "SELECT COUNT(*) FROM Reservation"));
            s.setNbConfirmees(compter(st, "SELECT COUNT(*) FROM Reservation WHERE statut = 'CONFIRMEE'"));
            s.setNbAnnulees(compter(st, "SELECT COUNT(*) FROM Reservation WHERE statut = 'ANNULEE'"));
            s.setNbAujourdhui(compter(st, "SELECT COUNT(*) FROM Reservation WHERE date = CURDATE() AND statut = 'CONFIRMEE'"));
            String sql = "SELECT s.nom, COUNT(r.id) FROM Salle s LEFT JOIN Reservation r ON r.idSalle = s.id "
                    + "AND r.statut = 'CONFIRMEE' GROUP BY s.id, s.nom ORDER BY COUNT(r.id) DESC, s.nom";
            try (ResultSet rs = st.executeQuery(sql)) {
                while (rs.next()) {
                    s.getReservationsParSalle().put(rs.getString(1), rs.getInt(2));
                }
            }
        }
        return s;
    }
}
