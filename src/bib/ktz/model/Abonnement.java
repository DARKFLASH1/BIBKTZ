package bib.ktz.model;

import bib.ktz.model.enums.StatutAbonnement;
import java.time.LocalDate;

public class Abonnement {

    private int id;
    private String type;                    
    private LocalDate dateDebut;
    private LocalDate dateFin;
    private StatutAbonnement statutPaiement; 
    private Utilisateur utilisateur;         
    private double montant;                  

    public Abonnement() {}

    public Abonnement(int id, String type, LocalDate dateDebut, LocalDate dateFin,StatutAbonnement statutPaiement, Utilisateur utilisateur, double montant) {
        this.id = id;
        this.type = type;
        this.dateDebut = dateDebut;
        this.dateFin = dateFin;
        this.statutPaiement = statutPaiement;
        this.utilisateur = utilisateur;
        this.montant = montant;
    }


    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public String getType() { return type; }
    public void setType(String type) { this.type = type; }

    public LocalDate getDateDebut() { return dateDebut; }
    public void setDateDebut(LocalDate dateDebut) { this.dateDebut = dateDebut; }

    public LocalDate getDateFin() { return dateFin; }
    public void setDateFin(LocalDate dateFin) { this.dateFin = dateFin; }

    public StatutAbonnement getStatutPaiement() { return statutPaiement; }
    public void setStatutPaiement(StatutAbonnement statutPaiement) { this.statutPaiement = statutPaiement; }

    public Utilisateur getUtilisateur() { return utilisateur; }
    public void setUtilisateur(Utilisateur utilisateur) { this.utilisateur = utilisateur; }

    public double getMontant() { return montant; }
    public void setMontant(double montant) { this.montant = montant; }

   
    public boolean isActif() {
        return statutPaiement == StatutAbonnement.PAYE
                && LocalDate.now().isBefore(dateFin.plusDays(1));
    }

    @Override
    public String toString() {
        return "Abonnement{id=" + id + ", type='" + type + "', utilisateur="
                + utilisateur.getNomComplet() + ", actif=" + isActif() + "}";
    }
}
