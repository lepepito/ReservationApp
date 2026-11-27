package reservation.net;

import java.io.Serializable;

public class Response implements Serializable {

    private static final long serialVersionUID = 1L;

    private final boolean succes;
    private final String message;
    private final Serializable donnees;

    public Response(boolean succes, String message, Serializable donnees) {
        this.succes = succes;
        this.message = message;
        this.donnees = donnees;
    }

    public static Response ok(String message, Serializable donnees) {
        return new Response(true, message, donnees);
    }

    public static Response erreur(String message) {
        return new Response(false, message, null);
    }

    public boolean isSucces() {
        return succes;
    }

    public String getMessage() {
        return message;
    }

    public Serializable getDonnees() {
        return donnees;
    }
}
