package reservation.db;

import reservation.model.Salle;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class SalleDAO {

    private Salle lire(ResultSet rs) throws SQLException {
        return new Salle(rs.getInt("id"), rs.getString("nom"), rs.getString("type"), rs.getInt("capacite"), rs.getBoolean("disponible"));
    }

    public List<Salle> lister() throws SQLException {
        List<Salle> salles = new ArrayList<>();
        try (Connection c = DatabaseConnection.getConnection();
             Statement st = c.createStatement();
             ResultSet rs = st.executeQuery("SELECT * FROM Salle ORDER BY nom")) {
            while (rs.next()) {
                salles.add(lire(rs));
            }
        }
        return salles;
    }

    public Salle ajouter(Salle s) throws SQLException {
        String sql = "INSERT INTO Salle (nom, type, capacite, disponible) VALUES (?, ?, ?, ?)";
        try (Connection c = DatabaseConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, s.getNom());
            ps.setString(2, s.getType());
            ps.setInt(3, s.getCapacite());
            ps.setBoolean(4, s.isDisponible());
            ps.executeUpdate();
            try (ResultSet cles = ps.getGeneratedKeys()) {
                if (cles.next()) {
                    s.setId(cles.getInt(1));
                }
            }
            return s;
        }
    }

    public boolean modifier(Salle s) throws SQLException {
        String sql = "UPDATE Salle SET nom = ?, type = ?, capacite = ?, disponible = ? WHERE id = ?";
        try (Connection c = DatabaseConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, s.getNom());
            ps.setString(2, s.getType());
            ps.setInt(3, s.getCapacite());
            ps.setBoolean(4, s.isDisponible());
            ps.setInt(5, s.getId());
            return ps.executeUpdate() == 1;
        }
    }

    public boolean supprimer(int id) throws SQLException {
        try (Connection c = DatabaseConnection.getConnection();
             PreparedStatement ps = c.prepareStatement("DELETE FROM Salle WHERE id = ?")) {
            ps.setInt(1, id);
            return ps.executeUpdate() == 1;
        }
    }
}
