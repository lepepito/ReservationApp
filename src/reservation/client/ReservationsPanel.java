package reservation.client;

import reservation.model.Reservation;
import reservation.model.Salle;
import reservation.net.Request;
import reservation.net.TypeRequete;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableRowSorter;
import java.awt.*;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

public class ReservationsPanel extends JPanel {

    private final MainFrame fenetre;
    private final DefaultTableModel modele = new DefaultTableModel(
            new String[]{"N°", "Salle", "Utilisateur", "Date", "Début", "Fin", "Motif", "Statut"}, 0) {
        @Override
        public boolean isCellEditable(int ligne, int colonne) {
            return false;
        }
    };
    private final JTable table = new JTable(modele);
    private final TableRowSorter<DefaultTableModel> tri = new TableRowSorter<>(modele);
    private final JComboBox<Salle> listeSalles = new JComboBox<>();
    private final JTextField champDate = new JTextField(LocalDate.now().toString(), 8);
    private final JTextField champDebut = new JTextField("08:30", 4);
    private final JTextField champFin = new JTextField("10:30", 4);
    private final JTextField champMotif = new JTextField(14);
    private final JTextField champRecherche = new JTextField(16);
    private final JLabel source = new JLabel(" ");
    private List<Reservation> reservations = new ArrayList<>();

    public ReservationsPanel(MainFrame fenetre) {
        super(new BorderLayout(5, 5));
        this.fenetre = fenetre;
        setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));

        table.setRowSorter(tri);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.getSelectionModel().addListSelectionListener(e -> {
            Reservation r = selectionSilencieuse();
            if (!e.getValueIsAdjusting() && r != null) {
                champDate.setText(r.getDate().toString());
                champDebut.setText(r.getHeureDebut().toString());
                champFin.setText(r.getHeureFin().toString());
                champMotif.setText(r.getMotif());
                for (int i = 0; i < listeSalles.getItemCount(); i++) {
                    if (listeSalles.getItemAt(i).getId() == r.getIdSalle()) {
                        listeSalles.setSelectedIndex(i);
                    }
                }
            }
        });

        JPanel haut = new JPanel(new FlowLayout(FlowLayout.LEFT));
        haut.add(new JLabel("Rechercher :"));
        haut.add(champRecherche);
        champRecherche.addActionListener(e -> filtrer());
        JButton boutonRechercher = new JButton("Rechercher");
        boutonRechercher.addActionListener(e -> filtrer());
        haut.add(boutonRechercher);
        haut.add(source);

        JPanel saisie = new JPanel(new FlowLayout(FlowLayout.LEFT));
        saisie.add(new JLabel("Salle"));
        saisie.add(listeSalles);
        saisie.add(new JLabel("Date (AAAA-MM-JJ)"));
        saisie.add(champDate);
        saisie.add(new JLabel("De"));
        saisie.add(champDebut);
        saisie.add(new JLabel("à"));
        saisie.add(champFin);
        saisie.add(new JLabel("Motif"));
        saisie.add(champMotif);

        JButton boutonAjouter = new JButton("Réserver");
        JButton boutonModifier = new JButton("Modifier");
        JButton boutonAnnuler = new JButton("Annuler la réservation");
        JButton boutonSupprimer = new JButton("Supprimer");
        JButton boutonActualiser = new JButton("Actualiser");
        boutonAjouter.addActionListener(e -> ajouter());
        boutonModifier.addActionListener(e -> modifier());
        boutonAnnuler.addActionListener(e -> annuler());
        boutonSupprimer.addActionListener(e -> supprimer());
        boutonActualiser.addActionListener(e -> actualiser());
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT));
        actions.add(boutonAjouter);
        actions.add(boutonModifier);
        actions.add(boutonAnnuler);
        actions.add(boutonSupprimer);
        actions.add(boutonActualiser);

        JPanel bas = new JPanel(new GridLayout(2, 1));
        bas.add(saisie);
        bas.add(actions);

        add(haut, BorderLayout.NORTH);
        add(new JScrollPane(table), BorderLayout.CENTER);
        add(bas, BorderLayout.SOUTH);
    }

    public List<Reservation> getReservations() {
        return reservations;
    }

    public void setSalles(List<Salle> salles) {
        Object choisie = listeSalles.getSelectedItem();
        listeSalles.removeAllItems();
        for (Salle s : salles) {
            listeSalles.addItem(s);
        }
        if (choisie instanceof Salle) {
            for (int i = 0; i < listeSalles.getItemCount(); i++) {
                if (listeSalles.getItemAt(i).getId() == ((Salle) choisie).getId()) {
                    listeSalles.setSelectedIndex(i);
                }
            }
        }
    }

    @SuppressWarnings("unchecked")
    public void actualiser() {
        fenetre.executer(new Request(TypeRequete.LISTER_RESERVATIONS, null), reponse ->
                afficher((List<Reservation>) reponse.getDonnees(), fenetre.getUtilisateur().estAdmin()
                        ? "Toutes les réservations (serveur)" : "Mes réservations (serveur)"));
    }

    public void afficher(List<Reservation> liste, String origine) {
        reservations = liste;
        modele.setRowCount(0);
        for (Reservation r : liste) {
            modele.addRow(new Object[]{r.getId(), r.getNomSalle(), r.getNomUtilisateur(), r.getDate().toString(),
                    r.getHeureDebut().toString(), r.getHeureFin().toString(), r.getMotif(), r.getStatut()});
        }
        source.setText("  " + origine + " : " + liste.size());
    }

    private void filtrer() {
        String texte = champRecherche.getText().trim();
        tri.setRowFilter(texte.isEmpty() ? null : RowFilter.regexFilter("(?i)" + Pattern.quote(texte)));
    }

    private Reservation selectionSilencieuse() {
        int ligneVue = table.getSelectedRow();
        return ligneVue < 0 ? null : reservations.get(table.convertRowIndexToModel(ligneVue));
    }

    private Reservation selection() {
        Reservation r = selectionSilencieuse();
        if (r == null) {
            JOptionPane.showMessageDialog(this, "Sélectionnez d'abord une réservation.");
        }
        return r;
    }

    private Reservation lireFormulaire() {
        Salle salle = (Salle) listeSalles.getSelectedItem();
        if (salle == null) {
            JOptionPane.showMessageDialog(this, "Aucune salle chargée : cliquez sur Actualiser.");
            return null;
        }
        try {
            return new Reservation(fenetre.getUtilisateur().getId(), salle.getId(), LocalDate.parse(champDate.getText().trim()),
                    LocalTime.parse(champDebut.getText().trim()), LocalTime.parse(champFin.getText().trim()), champMotif.getText().trim());
        } catch (DateTimeParseException e) {
            JOptionPane.showMessageDialog(this, "Date au format AAAA-MM-JJ et heures au format HH:MM.", "Erreur", JOptionPane.ERROR_MESSAGE);
            return null;
        }
    }

    private void apresModification(String message) {
        JOptionPane.showMessageDialog(this, message);
        fenetre.actualiserTout();
    }

    private void ajouter() {
        Reservation r = lireFormulaire();
        if (r != null) {
            fenetre.executer(new Request(TypeRequete.AJOUTER_RESERVATION, r), reponse -> apresModification(reponse.getMessage()));
        }
    }

    private void modifier() {
        Reservation choisie = selection();
        Reservation r = choisie == null ? null : lireFormulaire();
        if (r != null) {
            r.setId(choisie.getId());
            r.setStatut(choisie.getStatut());
            fenetre.executer(new Request(TypeRequete.MODIFIER_RESERVATION, r), reponse -> apresModification(reponse.getMessage()));
        }
    }

    private void annuler() {
        Reservation choisie = selection();
        if (choisie != null && JOptionPane.showConfirmDialog(this, "Annuler la réservation n°" + choisie.getId() + " ?",
                "Confirmation", JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION) {
            fenetre.executer(new Request(TypeRequete.ANNULER_RESERVATION, choisie.getId()), reponse -> apresModification(reponse.getMessage()));
        }
    }

    private void supprimer() {
        Reservation choisie = selection();
        if (choisie != null && JOptionPane.showConfirmDialog(this, "Supprimer définitivement la réservation n°" + choisie.getId() + " ?",
                "Confirmation", JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION) {
            fenetre.executer(new Request(TypeRequete.SUPPRIMER_RESERVATION, choisie.getId()), reponse -> apresModification(reponse.getMessage()));
        }
    }
}
