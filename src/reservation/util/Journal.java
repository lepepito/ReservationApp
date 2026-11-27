package reservation.util;

import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public final class Journal {

    private static final String FICHIER = "logs.txt";
    private static final DateTimeFormatter FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private Journal() {
    }

    public static synchronized void log(String utilisateur, String operation, String resultat) {
        try (PrintWriter out = new PrintWriter(new FileWriter(FICHIER, true))) {
            out.println(LocalDateTime.now().format(FORMAT) + " | " + utilisateur + " | " + operation + " | " + resultat);
        } catch (IOException e) {
            System.err.println("Impossible d'écrire dans " + FICHIER + " : " + e.getMessage());
        }
    }
}
