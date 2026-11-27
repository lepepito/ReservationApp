package reservation.test;

import reservation.client.ReservationClient;
import reservation.model.Reservation;
import reservation.model.Salle;
import reservation.net.Request;
import reservation.net.Response;
import reservation.net.TypeRequete;
import reservation.util.FichierService;

import java.io.File;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

public class TestCrud {

    private static int reussis = 0;
    private static int echoues = 0;

    private static void verifier(String test, boolean ok, String detail) {
        if (ok) {
            reussis++;
        } else {
            echoues++;
        }
        System.out.println((ok ? "[OK]     " : "[ECHEC]  ") + test + (detail == null ? "" : " -> " + detail));
    }

    @SuppressWarnings("unchecked")
    public static void main(String[] args) throws Exception {
        try (ReservationClient client = new ReservationClient("localhost", ReservationClient.PORT)) {
            Response r = client.envoyer(new Request(TypeRequete.LISTER_SALLES, null));
            verifier("Refus sans authentification", !r.isSucces(), r.getMessage());

            r = client.envoyer(new Request(TypeRequete.LOGIN, new String[]{"ahmed@ensas.ma", "mauvais"}));
            verifier("Authentification avec un mauvais mot de passe refusée", !r.isSucces(), r.getMessage());

            r = client.envoyer(new Request(TypeRequete.LOGIN, new String[]{"ahmed@ensas.ma", "ahmed123"}));
            verifier("Authentification correcte", r.isSucces(), r.getMessage());

            r = client.envoyer(new Request(TypeRequete.LISTER_SALLES, null));
            List<Salle> salles = (List<Salle>) r.getDonnees();
            verifier("Consultation des salles", r.isSucces() && !salles.isEmpty(), salles.size() + " salles");

            LocalDate jour = LocalDate.now().plusDays(200 + (int) (System.currentTimeMillis() % 100));
            Reservation nouvelle = new Reservation(0, 2, jour, LocalTime.of(9, 0), LocalTime.of(10, 0), "Test CRUD");
            r = client.envoyer(new Request(TypeRequete.AJOUTER_RESERVATION, nouvelle));
            Reservation creee = (Reservation) r.getDonnees();
            verifier("Ajout d'une réservation", r.isSucces() && creee != null && creee.getId() > 0, r.getMessage());

            r = client.envoyer(new Request(TypeRequete.AJOUTER_RESERVATION,
                    new Reservation(0, 2, jour, LocalTime.of(9, 30), LocalTime.of(11, 0), "Chevauchement")));
            verifier("Réservation qui chevauche refusée", !r.isSucces(), r.getMessage());

            r = client.envoyer(new Request(TypeRequete.AJOUTER_RESERVATION,
                    new Reservation(0, 5, jour, LocalTime.of(9, 0), LocalTime.of(10, 0), "Salle indisponible")));
            verifier("Salle indisponible refusée", !r.isSucces(), r.getMessage());

            r = client.envoyer(new Request(TypeRequete.LISTER_RESERVATIONS, null));
            List<Reservation> liste = (List<Reservation>) r.getDonnees();
            boolean trouvee = liste.stream().anyMatch(x -> x.getId() == creee.getId());
            verifier("Consultation des réservations", r.isSucces() && trouvee, liste.size() + " réservation(s) pour cet utilisateur");

            creee.setMotif("Test CRUD modifié");
            creee.setHeureFin(LocalTime.of(10, 30));
            r = client.envoyer(new Request(TypeRequete.MODIFIER_RESERVATION, creee));
            verifier("Modification de la réservation", r.isSucces() && "Test CRUD modifié".equals(((Reservation) r.getDonnees()).getMotif()), r.getMessage());

            r = client.envoyer(new Request(TypeRequete.ANNULER_RESERVATION, creee.getId()));
            verifier("Annulation de la réservation", r.isSucces(), r.getMessage());

            r = client.envoyer(new Request(TypeRequete.AJOUTER_SALLE, new Salle(0, "Pirate", "Cours", 10, true)));
            verifier("Ajout de salle refusé pour un utilisateur simple", !r.isSucces(), r.getMessage());

            r = client.envoyer(new Request(TypeRequete.LISTER_RESERVATIONS, null));
            liste = (List<Reservation>) r.getDonnees();
            File csv = new File("test-reservations.csv");
            File binaire = new File("test-reservations.dat");
            FichierService.exporterCsv(liste, csv);
            verifier("Export CSV", csv.exists() && csv.length() > 0, csv.getAbsolutePath());
            FichierService.sauvegarder(liste, binaire);
            List<Reservation> relues = FichierService.charger(binaire);
            verifier("Sauvegarde binaire puis relecture", relues.size() == liste.size(), relues.size() + " réservations relues");

            r = client.envoyer(new Request(TypeRequete.SUPPRIMER_RESERVATION, creee.getId()));
            verifier("Suppression de la réservation", r.isSucces(), r.getMessage());

            client.envoyer(new Request(TypeRequete.LOGOUT, null));
        }
        File logs = new File("logs.txt");
        verifier("Fichier logs.txt généré", logs.exists() && logs.length() > 0, logs.getAbsolutePath()
                + " (le serveur doit être lancé depuis le même dossier)");
        System.out.println();
        System.out.println(reussis + " tests réussis, " + echoues + " échoués");
    }
}
