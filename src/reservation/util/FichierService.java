package reservation.util;

import reservation.model.Reservation;

import java.io.*;
import java.util.ArrayList;
import java.util.List;

public final class FichierService {

    private FichierService() {
    }

    public static void exporterCsv(List<Reservation> reservations, File fichier) throws IOException {
        try (PrintWriter out = new PrintWriter(new OutputStreamWriter(new FileOutputStream(fichier), "UTF-8"))) {
            out.println("id;salle;utilisateur;date;heureDebut;heureFin;motif;statut");
            for (Reservation r : reservations) {
                out.println(r.getId() + ";" + r.getNomSalle() + ";" + r.getNomUtilisateur() + ";" + r.getDate() + ";"
                        + r.getHeureDebut() + ";" + r.getHeureFin() + ";" + (r.getMotif() == null ? "" : r.getMotif().replace(';', ',')) + ";" + r.getStatut());
            }
        }
    }

    public static void sauvegarder(List<Reservation> reservations, File fichier) throws IOException {
        try (ObjectOutputStream out = new ObjectOutputStream(new BufferedOutputStream(new FileOutputStream(fichier)))) {
            out.writeObject(new ArrayList<>(reservations));
        }
    }

    @SuppressWarnings("unchecked")
    public static List<Reservation> charger(File fichier) throws IOException, ClassNotFoundException {
        try (ObjectInputStream in = new ObjectInputStream(new BufferedInputStream(new FileInputStream(fichier)))) {
            return (List<Reservation>) in.readObject();
        }
    }
}
