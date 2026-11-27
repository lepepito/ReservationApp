package reservation.client;

import reservation.model.Utilisateur;
import reservation.net.Request;
import reservation.net.Response;
import reservation.net.TypeRequete;

import javax.swing.*;
import java.awt.*;
import java.util.concurrent.ExecutionException;

public class LoginFrame extends JFrame {

    private final JTextField champServeur = new JTextField("localhost", 16);
    private final JTextField champEmail = new JTextField(16);
    private final JPasswordField champMotDePasse = new JPasswordField(16);
    private final JButton boutonConnexion = new JButton("Se connecter");
    private final JLabel etat = new JLabel(" ", SwingConstants.CENTER);

    public LoginFrame() {
        super("Réservation de salles - Connexion");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

        JPanel grille = new JPanel(new GridLayout(3, 2, 8, 8));
        grille.add(new JLabel("Serveur :"));
        grille.add(champServeur);
        grille.add(new JLabel("Email :"));
        grille.add(champEmail);
        grille.add(new JLabel("Mot de passe :"));
        grille.add(champMotDePasse);

        JLabel aide = new JLabel("<html><small>Comptes de test : admin@ensas.ma / admin123, ahmed@ensas.ma / ahmed123</small></html>");
        etat.setForeground(new Color(180, 30, 30));

        JPanel bas = new JPanel(new BorderLayout(5, 5));
        bas.add(boutonConnexion, BorderLayout.NORTH);
        bas.add(etat, BorderLayout.CENTER);
        bas.add(aide, BorderLayout.SOUTH);

        JPanel contenu = new JPanel(new BorderLayout(10, 10));
        contenu.setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));
        contenu.add(grille, BorderLayout.CENTER);
        contenu.add(bas, BorderLayout.SOUTH);
        setContentPane(contenu);

        boutonConnexion.addActionListener(e -> connecter());
        getRootPane().setDefaultButton(boutonConnexion);
        pack();
        setLocationRelativeTo(null);
        setVisible(true);
    }

    private void connecter() {
        String hote = champServeur.getText().trim();
        String email = champEmail.getText().trim();
        String motDePasse = new String(champMotDePasse.getPassword());
        if (email.isEmpty() || motDePasse.isEmpty()) {
            etat.setText("Email et mot de passe obligatoires.");
            return;
        }
        boutonConnexion.setEnabled(false);
        etat.setText("Connexion en cours...");

        new SwingWorker<Object[], Void>() {
            @Override
            protected Object[] doInBackground() throws Exception {
                ReservationClient client = new ReservationClient(hote, ReservationClient.PORT);
                Response reponse = client.envoyer(new Request(TypeRequete.LOGIN, new String[]{email, motDePasse}));
                if (!reponse.isSucces()) {
                    client.close();
                }
                return new Object[]{client, reponse};
            }

            @Override
            protected void done() {
                boutonConnexion.setEnabled(true);
                try {
                    Object[] resultat = get();
                    Response reponse = (Response) resultat[1];
                    if (reponse.isSucces()) {
                        new MainFrame((ReservationClient) resultat[0], (Utilisateur) reponse.getDonnees(), hote, email, motDePasse);
                        dispose();
                    } else {
                        etat.setText(reponse.getMessage());
                    }
                } catch (ExecutionException e) {
                    etat.setText("Serveur injoignable : lancez ReservationServer.");
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }
        }.execute();
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new LoginFrame());
    }
}
