package reservation.net;

import java.io.Serializable;

public class Request implements Serializable {

    private static final long serialVersionUID = 1L;

    private final TypeRequete type;
    private final Serializable donnees;

    public Request(TypeRequete type, Serializable donnees) {
        this.type = type;
        this.donnees = donnees;
    }

    public TypeRequete getType() {
        return type;
    }

    public Serializable getDonnees() {
        return donnees;
    }
}
