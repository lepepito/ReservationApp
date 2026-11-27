package reservation.client;

import reservation.model.Reservation;
import reservation.model.Utilisateur;
import reservation.net.Request;
import reservation.net.Response;
import reservation.net.TypeRequete;
import reservation.util.FichierService;
import reservation.util.Journal;

import javax.swing.*;
import java.awt.*;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.File;
import java.io.IOException;
import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;

public class MainFrame extends JFrame {

    private ReservationClient client;
    private final Utilisateur utilisateur;
    private final String hote;
    private final String email;
    private final String motDePasse;
    private boolean reconnexionEnCours = false;

    private final JLabel barreEtat = new JLabel();
    private final DashboardPanel tableauDeBord;
    private final ReservationsPanel reservations;
    private final SallesPanel salles;

    public MainFrame(ReservationClient client, Utilisateur utilisateur, String hote, String email, String motDePasse) {
        super("Réservation de salles - " + utilisateur);
        this.client = client;
        this.utilisateur = utilisateur;
        this.hote = hote;
        this.email = email;
        this.motDePasse = motDePasse;
        setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);

        tableauDeBord = new DashboardPanel(this);
        reservations = new ReservationsPanel(this);
        salles = new SallesPanel(this);

        JTabbedPane onglets = new JTabbedPane();
        onglets.addTab("Tableau de bord", tableauDeBord);
        onglets.addTab("Réservations", reservations);
        onglets.addTab(utilisateur.estAdmin() ? "Administration des salles" : "Salles", salles);
        onglets.addChangeListener(e -> {
            Component choisi = onglets.getSelectedComponent();
            if (choisi == tableauDeBord) {
                tableauDeBord.actualiser();
            } else if (choisi == salles) {
                salles.actualiser();
            }
        });

        setJMenuBar(creerMenu());
        barreEtat.setBorder(BorderFactory.createEmptyBorder(4, 8, 4, 8));
        majBarreEtat(true);
        add(onglets, BorderLayout.CENTER);
        add(barreEtat, BorderLayout.SOUTH);

        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                quitter();
            }
        });

        setSize(980, 600);
        setLocationRelativeTo(null);
        setVisible(true);
        actualiserTout();
    }

    private JMenuBar creerMenu() {
        JMenuBar barre = new JMenuBar();
        JMenu fichier = new JMenu("Fichier");
        JMenuItem exporter = new JMenuItem("Exporter les réservations (CSV)...");
        JMenuItem sauvegarder = new JMenuItem("Sauvegarder les réservations (binaire)...");
        JMenuItem ouvrir = new JMenuItem("Ouvrir une sauvegarde binaire...");
        JMenuItem reconnecter = new JMenuItem("Se reconnecter au serveur");
        JMenuItem quitter = new JMenuItem("Quitter");
        exporter.addActionListener(e -> exporterCsv());
        sauvegarder.addActionListener(e -> sauvegarderBinaire());
        ouvrir.addActionListener(e -> ouvrirBinaire());
        reconnecter.addActionListener(e -> reconnecter());
        quitter.addActionListener(e -> quitter());
        fichier.add(exporter);
        fichier.add(sauvegarder);
        fichier.add(ouvrir);
        fichier.addSeparator();
        fichier.add(reconnecter);
        fichier.add(quitter);
        barre.add(fichier);
        return barre;
    }

    public Utilisateur getUtilisateur() {
        return utilisateur;
    }

    public void actualiserTout() {
        salles.actualiser();
        reservations.actualiser();
        tableauDeBord.actualiser();
    }

    public void sallesChargees(List<reservation.model.Salle> liste) {
        reservations.setSalles(liste);
    }

    private void majBarreEtat(boolean connecte) {
        barreEtat.setText(connecte
                ? " Connecté : " + utilisateur.getNom() + " (" + utilisateur.getRole() + ") - serveur " + hote + ":" + ReservationClient.PORT
                : " Déconnecté du serveur - Fichier > Se reconnecter au serveur");
        barreEtat.setForeground(connecte ? new Color(30, 110, 50) : new Color(180, 30, 30));
    }

    public void executer(Request requete, Consumer<Response> siSucces) {
        if (client == null) {
            connexionPerdue();
            return;
        }
        final ReservationClient courant = client;
        setCursor(Cursor.getPredefinedCursor(Cursor.WAIT_CURSOR));
        new SwingWorker<Response, Void>() {
            @Override
            protected Response doInBackground() throws Exception {
                return courant.envoyer(requete);
            }

            @Override
            protected void done() {
                setCursor(Cursor.getDefaultCursor());
                try {
                    Response reponse = get();
                    if (reponse.isSucces()) {
                        siSucces.accept(reponse);
                    } else {
                        JOptionPane.showMessageDialog(MainFrame.this, reponse.getMessage(), "Opération refusée", JOptionPane.WARNING_MESSAGE);
                    }
                } catch (ExecutionException e) {
                    connexionPerdue();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }
        }.execute();
    }

    private void connexionPerdue() {
        if (reconnexionEnCours) {
            return;
        }
        reconnexionEnCours = true;
        if (client != null) {
            client.close();
            client = null;
        }
        majBarreEtat(false);
        Journal.log(email, "CONNEXION_PERDUE", "le client a perdu la connexion avec le serveur");
        int choix = JOptionPane.showConfirmDialog(this,
                "La connexion avec le serveur est perdue.\nVoulez-vous vous reconnecter ?",
                "Connexion perdue", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        reconnexionEnCours = false;
        if (choix == JOptionPane.YES_OPTION) {
            reconnecter();
        }
    }

    private void reconnecter() {
        if (reconnexionEnCours) {
            return;
        }
        reconnexionEnCours = true;
        new SwingWorker<ReservationClient, Void>() {
            @Override
            protected ReservationClient doInBackground() throws Exception {
                ReservationClient nouveau = new ReservationClient(hote, ReservationClient.PORT);
                Response reponse = nouveau.envoyer(new Request(TypeRequete.LOGIN, new String[]{email, motDePasse}));
                if (!reponse.isSucces()) {
                    nouveau.close();
                    throw new IOException(reponse.getMessage());
                }
                return nouveau;
            }

            @Override
            protected void done() {
                reconnexionEnCours = false;
                try {
                    if (client != null) {
                        client.close();
                    }
                    client = get();
                    majBarreEtat(true);
                    actualiserTout();
                    JOptionPane.showMessageDialog(MainFrame.this, "Reconnecté au serveur.");
                } catch (ExecutionException e) {
                    majBarreEtat(false);
                    JOptionPane.showMessageDialog(MainFrame.this,
                            "Le serveur est toujours injoignable.\nVous pouvez continuer hors ligne (ouvrir une sauvegarde binaire).",
                            "Serveur injoignable", JOptionPane.ERROR_MESSAGE);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }
        }.execute();
    }

    private File choisirFichier(String nomParDefaut, boolean enregistrer) {
        JFileChooser choix = new JFileChooser(new File("."));
        choix.setSelectedFile(new File(nomParDefaut));
        int resultat = enregistrer ? choix.showSaveDialog(this) : choix.showOpenDialog(this);
        return resultat == JFileChooser.APPROVE_OPTION ? choix.getSelectedFile() : null;
    }

    private void exporterCsv() {
        File fichier = choisirFichier("reservations.csv", true);
        if (fichier == null) {
            return;
        }
        try {
            FichierService.exporterCsv(reservations.getReservations(), fichier);
            Journal.log(email, "EXPORT_CSV", "SUCCES - " + reservations.getReservations().size() + " réservations dans " + fichier.getName());
            JOptionPane.showMessageDialog(this, "Export terminé : " + fichier.getAbsolutePath());
        } catch (IOException e) {
            Journal.log(email, "EXPORT_CSV", "ECHEC - " + e.getMessage());
            JOptionPane.showMessageDialog(this, "Export impossible : " + e.getMessage(), "Erreur", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void sauvegarderBinaire() {
        File fichier = choisirFichier("reservations.dat", true);
        if (fichier == null) {
            return;
        }
        try {
            FichierService.sauvegarder(reservations.getReservations(), fichier);
            Journal.log(email, "SAUVEGARDE_BINAIRE", "SUCCES - " + fichier.getName());
            JOptionPane.showMessageDialog(this, "Sauvegarde terminée : " + fichier.getAbsolutePath());
        } catch (IOException e) {
            Journal.log(email, "SAUVEGARDE_BINAIRE", "ECHEC - " + e.getMessage());
            JOptionPane.showMessageDialog(this, "Sauvegarde impossible : " + e.getMessage(), "Erreur", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void ouvrirBinaire() {
        File fichier = choisirFichier("reservations.dat", false);
        if (fichier == null) {
            return;
        }
        try {
            List<Reservation> liste = FichierService.charger(fichier);
            reservations.afficher(liste, "Sauvegarde " + fichier.getName() + " (lecture seule, " + liste.size() + " réservations)");
            Journal.log(email, "LECTURE_BINAIRE", "SUCCES - " + liste.size() + " réservations lues");
        } catch (IOException | ClassNotFoundException e) {
            Journal.log(email, "LECTURE_BINAIRE", "ECHEC - " + e.getMessage());
            JOptionPane.showMessageDialog(this, "Lecture impossible : " + e.getMessage(), "Erreur", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void quitter() {
        if (client != null) {
            try {
                client.envoyer(new Request(TypeRequete.LOGOUT, null));
            } catch (IOException ignored) {
            }
            client.close();
        }
        dispose();
        System.exit(0);
    }
}
