package reservation.model;

import java.io.Serializable;
import java.util.LinkedHashMap;
import java.util.Map;

public class Statistiques implements Serializable {

    private static final long serialVersionUID = 1L;

    private int nbSalles;
    private int nbSallesDisponibles;
    private int nbReservations;
    private int nbConfirmees;
    private int nbAnnulees;
    private int nbAujourdhui;
    private final Map<String, Integer> reservationsParSalle = new LinkedHashMap<>();

    public int getNbSalles() { return nbSalles; }
    public void setNbSalles(int nbSalles) { this.nbSalles = nbSalles; }
    public int getNbSallesDisponibles() { return nbSallesDisponibles; }
    public void setNbSallesDisponibles(int nbSallesDisponibles) { this.nbSallesDisponibles = nbSallesDisponibles; }
    public int getNbReservations() { return nbReservations; }
    public void setNbReservations(int nbReservations) { this.nbReservations = nbReservations; }
    public int getNbConfirmees() { return nbConfirmees; }
    public void setNbConfirmees(int nbConfirmees) { this.nbConfirmees = nbConfirmees; }
    public int getNbAnnulees() { return nbAnnulees; }
    public void setNbAnnulees(int nbAnnulees) { this.nbAnnulees = nbAnnulees; }
    public int getNbAujourdhui() { return nbAujourdhui; }
    public void setNbAujourdhui(int nbAujourdhui) { this.nbAujourdhui = nbAujourdhui; }
    public Map<String, Integer> getReservationsParSalle() { return reservationsParSalle; }
}
