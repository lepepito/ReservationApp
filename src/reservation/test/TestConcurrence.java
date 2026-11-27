package reservation.test;

import reservation.client.ReservationClient;
import reservation.model.Reservation;
import reservation.model.Utilisateur;
import reservation.net.Request;
import reservation.net.Response;
import reservation.net.TypeRequete;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.AtomicInteger;

public class TestConcurrence {

    public static void main(String[] args) throws Exception {
        String[][] comptes = {{"ahmed@ensas.ma", "ahmed123"}, {"riyad@ensas.ma", "riyad123"}, {"sara@ensas.ma", "sara123"}};
        LocalTime[][] horaires = {
                {LocalTime.of(10, 0), LocalTime.of(12, 0)},
                {LocalTime.of(10, 30), LocalTime.of(11, 30)},
                {LocalTime.of(11, 0), LocalTime.of(13, 0)}};
        LocalDate jour = LocalDate.now().plusDays(30 + (int) (System.currentTimeMillis() % 150));
        int idSalle = 1;

        CountDownLatch prets = new CountDownLatch(comptes.length);
        CountDownLatch depart = new CountDownLatch(1);
        AtomicInteger succes = new AtomicInteger();
        List<String> resultats = Collections.synchronizedList(new ArrayList<>());
        List<Thread> threads = new ArrayList<>();

        System.out.println(comptes.length + " clients se connectent en même temps et réservent la même salle le " + jour
                + " sur des horaires qui se chevauchent...");
        for (int i = 0; i < comptes.length; i++) {
            final int n = i;
            Thread t = new Thread(() -> {
                try (ReservationClient client = new ReservationClient("localhost", ReservationClient.PORT)) {
                    Response login = client.envoyer(new Request(TypeRequete.LOGIN, comptes[n]));
                    Utilisateur u = (Utilisateur) login.getDonnees();
                    Reservation r = new Reservation(u.getId(), idSalle, jour, horaires[n][0], horaires[n][1], "Test concurrence");
                    prets.countDown();
                    depart.await();
                    Response reponse = client.envoyer(new Request(TypeRequete.AJOUTER_RESERVATION, r));
                    if (reponse.isSucces()) {
                        succes.incrementAndGet();
                    }
                    resultats.add(String.format("%-16s %s-%s : %s", u.getNom(), horaires[n][0], horaires[n][1],
                            (reponse.isSucces() ? "RÉSERVÉ - " : "REFUSÉ - ") + reponse.getMessage()));
                    client.envoyer(new Request(TypeRequete.LOGOUT, null));
                } catch (Exception e) {
                    resultats.add("Client " + (n + 1) + " : erreur " + e);
                    prets.countDown();
                }
            }, "client-test-" + (i + 1));
            threads.add(t);
            t.start();
        }
        prets.await();
        depart.countDown();
        for (Thread t : threads) {
            t.join();
        }
        for (String ligne : resultats) {
            System.out.println("  " + ligne);
        }
        System.out.println(succes.get() == 1
                ? "TEST RÉUSSI : une seule réservation acceptée, les autres ont reçu un message d'indisponibilité."
                : "TEST ÉCHOUÉ : " + succes.get() + " réservations acceptées.");
    }
}
