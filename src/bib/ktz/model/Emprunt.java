package bib.ktz.model;

import bib.ktz.model.enums.StatutEmprunt;
import java.time.LocalDate;

public class Emprunt {

    private int id;
    private LocalDate dateDebut;            
    private LocalDate dateRetourPrevue;
    private LocalDate dateRetourReelle;     
    private StatutEmprunt statut;           
    private Utilisateur utilisateur;        
    private Exemplaire exemplaire;          

    /** Taux d'amende en FCFA par jour de retard. Valeur unique à modifier ici si besoin. */
    public static final double TAUX_AMENDE_PAR_JOUR = 100.0;

    public Emprunt() {}

    public Emprunt(int id, LocalDate dateDebut, LocalDate dateRetourPrevue,
                   LocalDate dateRetourReelle, StatutEmprunt statut,
                   Utilisateur utilisateur, Exemplaire exemplaire) {
        this.id = id;
        this.dateDebut = dateDebut;
        this.dateRetourPrevue = dateRetourPrevue;
        this.dateRetourReelle = dateRetourReelle;
        this.statut = statut;
        this.utilisateur = utilisateur;
        this.exemplaire = exemplaire;
    }


    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public LocalDate getDateDebut() { return dateDebut; }
    public void setDateDebut(LocalDate dateDebut) { this.dateDebut = dateDebut; }

    public LocalDate getDateRetourPrevue() { return dateRetourPrevue; }
    public void setDateRetourPrevue(LocalDate dateRetourPrevue) { this.dateRetourPrevue = dateRetourPrevue; }

    public LocalDate getDateRetourReelle() { return dateRetourReelle; }
    public void setDateRetourReelle(LocalDate dateRetourReelle) { this.dateRetourReelle = dateRetourReelle; }

    public StatutEmprunt getStatut() { return statut; }
    public void setStatut(StatutEmprunt statut) { this.statut = statut; }

    public Utilisateur getUtilisateur() { return utilisateur; }
    public void setUtilisateur(Utilisateur utilisateur) { this.utilisateur = utilisateur; }

    public Exemplaire getExemplaire() { return exemplaire; }
    public void setExemplaire(Exemplaire exemplaire) { this.exemplaire = exemplaire; }

    
    public boolean estEnRetard() {
        return dateRetourReelle == null && LocalDate.now().isAfter(dateRetourPrevue);
    }

    
    public long getNbJoursRetard() {
        if (!estEnRetard()) return 0;
        return java.time.temporal.ChronoUnit.DAYS.between(dateRetourPrevue, LocalDate.now());
    }

    
    public double calculerAmende() {
        return getNbJoursRetard() * TAUX_AMENDE_PAR_JOUR;
    }

    @Override
    public String toString() {
        return "Emprunt{id=" + id + ", utilisateur=" + utilisateur.getNomComplet()
                + ", livre=" + exemplaire.getLivre().getTitre()
                + ", statut=" + statut + "}";
    }
}
