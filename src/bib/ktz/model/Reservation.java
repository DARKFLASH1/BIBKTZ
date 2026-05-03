package bib.ktz.model;

import bib.ktz.model.enums.StatutReservation;
import java.time.LocalDate;

public class Reservation {

    private int id;
    private LocalDate dateReservation;
    private StatutReservation statut;   
    private Utilisateur utilisateur;    
    private Livre livre;                

    public Reservation() {}

    public Reservation(int id, LocalDate dateReservation, StatutReservation statut,
                       Utilisateur utilisateur, Livre livre) {
        this.id = id;
        this.dateReservation = dateReservation;
        this.statut = statut;
        this.utilisateur = utilisateur;
        this.livre = livre;
    }


    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public LocalDate getDateReservation() { return dateReservation; }
    public void setDateReservation(LocalDate dateReservation) { this.dateReservation = dateReservation; }

    public StatutReservation getStatut() { return statut; }
    public void setStatut(StatutReservation statut) { this.statut = statut; }

    public Utilisateur getUtilisateur() { return utilisateur; }
    public void setUtilisateur(Utilisateur utilisateur) { this.utilisateur = utilisateur; }

    public Livre getLivre() { return livre; }
    public void setLivre(Livre livre) { this.livre = livre; }

    @Override
    public String toString() {
        return "Reservation{id=" + id + ", utilisateur=" + utilisateur.getNomComplet()
                + ", livre=" + livre.getTitre() + ", statut=" + statut + "}";
    }
}
