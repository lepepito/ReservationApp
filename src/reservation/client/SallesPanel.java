package reservation.client;

import reservation.model.Salle;
import reservation.net.Request;
import reservation.net.TypeRequete;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;

public class SallesPanel extends JPanel {

    private final MainFrame fenetre;
    private final DefaultTableModel modele = new DefaultTableModel(new String[]{"N°", "Nom", "Type", "Capacité", "Disponible"}, 0) {
        @Override
        public boolean isCellEditable(int ligne, int colonne) {
            return false;
        }
    };
    private final JTable table = new JTable(modele);
    private final JTextField champNom = new JTextField(12);
    private final JTextField champType = new JTextField(10);
    private final JTextField champCapacite = new JTextField(4);
    private final JCheckBox caseDisponible = new JCheckBox("Disponible", true);
    private List<Salle> salles = new ArrayList<>();

    public SallesPanel(MainFrame fenetre) {
        super(new BorderLayout(5, 5));
        this.fenetre = fenetre;
        setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));

        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.getSelectionModel().addListSelectionListener(e -> {
            int ligne = table.getSelectedRow();
            if (!e.getValueIsAdjusting() && ligne >= 0) {
                Salle s = salles.get(ligne);
                champNom.setText(s.getNom());
                champType.setText(s.getType());
                champCapacite.setText(String.valueOf(s.getCapacite()));
                caseDisponible.setSelected(s.isDisponible());
            }
        });

        JButton boutonActualiser = new JButton("Actualiser");
        boutonActualiser.addActionListener(e -> actualiser());
        JPanel bas = new JPanel(new FlowLayout(FlowLayout.LEFT));
        if (fenetre.getUtilisateur().estAdmin()) {
            bas.add(new JLabel("Nom"));
            bas.add(champNom);
            bas.add(new JLabel("Type"));
            bas.add(champType);
            bas.add(new JLabel("Capacité"));
            bas.add(champCapacite);
            bas.add(caseDisponible);
            JButton boutonAjouter = new JButton("Ajouter");
            JButton boutonModifier = new JButton("Modifier");
            JButton boutonSupprimer = new JButton("Supprimer");
            boutonAjouter.addActionListener(e -> ajouter());
            boutonModifier.addActionListener(e -> modifier());
            boutonSupprimer.addActionListener(e -> supprimer());
            bas.add(boutonAjouter);
            bas.add(boutonModifier);
            bas.add(boutonSupprimer);
        } else {
            bas.add(new JLabel("Consultation des salles (la gestion est réservée à l'administrateur)."));
        }
        bas.add(boutonActualiser);

        add(new JScrollPane(table), BorderLayout.CENTER);
        add(bas, BorderLayout.SOUTH);
    }

    @SuppressWarnings("unchecked")
    public void actualiser() {
        fenetre.executer(new Request(TypeRequete.LISTER_SALLES, null), reponse -> {
            salles = (List<Salle>) reponse.getDonnees();
            modele.setRowCount(0);
            for (Salle s : salles) {
                modele.addRow(new Object[]{s.getId(), s.getNom(), s.getType(), s.getCapacite(), s.isDisponible() ? "Oui" : "Non"});
            }
            fenetre.sallesChargees(salles);
        });
    }

    private Salle lireFormulaire() {
        try {
            int capacite = Integer.parseInt(champCapacite.getText().trim());
            return new Salle(0, champNom.getText().trim(), champType.getText().trim(), capacite, caseDisponible.isSelected());
        } catch (NumberFormatException e) {
            JOptionPane.showMessageDialog(this, "La capacité doit être un nombre entier.", "Erreur", JOptionPane.ERROR_MESSAGE);
            return null;
        }
    }

    private Salle selection() {
        int ligne = table.getSelectedRow();
        if (ligne < 0) {
            JOptionPane.showMessageDialog(this, "Sélectionnez d'abord une salle.");
            return null;
        }
        return salles.get(ligne);
    }

    private void ajouter() {
        Salle s = lireFormulaire();
        if (s != null) {
            fenetre.executer(new Request(TypeRequete.AJOUTER_SALLE, s), reponse -> fenetre.actualiserTout());
        }
    }

    private void modifier() {
        Salle choisie = selection();
        Salle s = choisie == null ? null : lireFormulaire();
        if (s != null) {
            s.setId(choisie.getId());
            fenetre.executer(new Request(TypeRequete.MODIFIER_SALLE, s), reponse -> fenetre.actualiserTout());
        }
    }

    private void supprimer() {
        Salle choisie = selection();
        if (choisie != null && JOptionPane.showConfirmDialog(this, "Supprimer la salle " + choisie.getNom()
                + " et toutes ses réservations ?", "Confirmation", JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION) {
            fenetre.executer(new Request(TypeRequete.SUPPRIMER_SALLE, choisie.getId()), reponse -> fenetre.actualiserTout());
        }
    }
}
