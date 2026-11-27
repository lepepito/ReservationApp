package reservation;

import reservation.client.LoginFrame;
import reservation.server.ReservationServer;

import javax.swing.*;
import java.awt.*;
import java.io.OutputStream;
import java.io.PrintStream;

public class Lanceur {

    public static void main(String[] args) {
        if (args.length > 0 && args[0].equalsIgnoreCase("serveur")) {
            lancerServeur();
            return;
        }
        if (args.length > 0 && args[0].equalsIgnoreCase("client")) {
            LoginFrame.main(args);
            return;
        }
        SwingUtilities.invokeLater(() -> {
            String[] choix = {"Lancer le serveur", "Lancer un client"};
            int reponse = JOptionPane.showOptionDialog(null, "Que voulez-vous lancer ?", "Réservation de salles",
                    JOptionPane.DEFAULT_OPTION, JOptionPane.QUESTION_MESSAGE, null, choix, choix[1]);
            if (reponse == 0) {
                ouvrirFenetreServeur();
            } else if (reponse == 1) {
                new LoginFrame();
            }
        });
    }

    private static void lancerServeur() {
        try {
            ReservationServer.main(new String[0]);
        } catch (Exception e) {
            System.out.println("Erreur du serveur : " + e.getMessage());
        }
    }

    private static void ouvrirFenetreServeur() {
        JTextArea console = new JTextArea();
        console.setEditable(false);
        console.setFont(new Font("Monospaced", Font.PLAIN, 13));
        PrintStream sortie = new PrintStream(new OutputStream() {
            @Override
            public void write(int b) {
                write(new byte[]{(byte) b}, 0, 1);
            }

            @Override
            public void write(byte[] b, int debut, int longueur) {
                String texte = new String(b, debut, longueur);
                SwingUtilities.invokeLater(() -> console.append(texte));
            }
        }, true);
        System.setOut(sortie);
        System.setErr(sortie);

        JButton boutonArreter = new JButton("Arrêter le serveur");
        boutonArreter.addActionListener(e -> System.exit(0));
        JFrame fenetre = new JFrame("ReservationServer - port " + ReservationServer.PORT);
        fenetre.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        fenetre.add(new JScrollPane(console), BorderLayout.CENTER);
        fenetre.add(boutonArreter, BorderLayout.SOUTH);
        fenetre.setSize(620, 320);
        fenetre.setLocationRelativeTo(null);
        fenetre.setVisible(true);

        Thread serveur = new Thread(Lanceur::lancerServeur, "serveur");
        serveur.setDaemon(true);
        serveur.start();
    }
}
