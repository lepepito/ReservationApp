package reservation.client;

import reservation.model.Statistiques;
import reservation.net.Request;
import reservation.net.TypeRequete;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.Map;

public class DashboardPanel extends JPanel {

    private final MainFrame fenetre;
    private final JLabel nbSalles = chiffre();
    private final JLabel nbDisponibles = chiffre();
    private final JLabel nbReservations = chiffre();
    private final JLabel nbConfirmees = chiffre();
    private final JLabel nbAnnulees = chiffre();
    private final JLabel nbAujourdhui = chiffre();
    private final DefaultTableModel modele = new DefaultTableModel(new String[]{"Salle", "Réservations confirmées", "Part"}, 0) {
        @Override
        public boolean isCellEditable(int ligne, int colonne) {
            return false;
        }
    };

    public DashboardPanel(MainFrame fenetre) {
        super(new BorderLayout(10, 10));
        this.fenetre = fenetre;
        setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        JPanel cartes = new JPanel(new GridLayout(2, 3, 10, 10));
        cartes.add(carte("Salles", nbSalles));
        cartes.add(carte("Salles disponibles", nbDisponibles));
        cartes.add(carte("Réservations (total)", nbReservations));
        cartes.add(carte("Confirmées", nbConfirmees));
        cartes.add(carte("Annulées", nbAnnulees));
        cartes.add(carte("Aujourd'hui", nbAujourdhui));

        JButton boutonActualiser = new JButton("Actualiser");
        boutonActualiser.addActionListener(e -> actualiser());
        JPanel bas = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        bas.add(boutonActualiser);

        add(cartes, BorderLayout.NORTH);
        add(new JScrollPane(new JTable(modele)), BorderLayout.CENTER);
        add(bas, BorderLayout.SOUTH);
    }

    private static JLabel chiffre() {
        JLabel label = new JLabel("-", SwingConstants.CENTER);
        label.setFont(label.getFont().deriveFont(Font.BOLD, 28f));
        return label;
    }

    private JPanel carte(String titre, JLabel valeur) {
        JPanel carte = new JPanel(new BorderLayout());
        carte.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(new Color(200, 205, 215)),
                BorderFactory.createEmptyBorder(8, 8, 8, 8)));
        carte.add(valeur, BorderLayout.CENTER);
        carte.add(new JLabel(titre, SwingConstants.CENTER), BorderLayout.SOUTH);
        return carte;
    }

    public void actualiser() {
        fenetre.executer(new Request(TypeRequete.STATISTIQUES, null), reponse -> afficher((Statistiques) reponse.getDonnees()));
    }

    private void afficher(Statistiques s) {
        nbSalles.setText(String.valueOf(s.getNbSalles()));
        nbDisponibles.setText(String.valueOf(s.getNbSallesDisponibles()));
        nbReservations.setText(String.valueOf(s.getNbReservations()));
        nbConfirmees.setText(String.valueOf(s.getNbConfirmees()));
        nbAnnulees.setText(String.valueOf(s.getNbAnnulees()));
        nbAujourdhui.setText(String.valueOf(s.getNbAujourdhui()));
        modele.setRowCount(0);
        for (Map.Entry<String, Integer> e : s.getReservationsParSalle().entrySet()) {
            String part = s.getNbConfirmees() == 0 ? "0 %" : Math.round(100.0 * e.getValue() / s.getNbConfirmees()) + " %";
            modele.addRow(new Object[]{e.getKey(), e.getValue(), part});
        }
    }
}
