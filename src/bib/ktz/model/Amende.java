package bib.ktz.model;

import bib.ktz.model.enums.StatutAmende;
import java.time.LocalDate;


public class Amende {

    private int id;
    private double montant;         
    private String raison;
    private LocalDate date;
    private StatutAmende statut;    
    private Emprunt emprunt;        

    public Amende() {}

    public Amende(int id, double montant, String raison, LocalDate date,
                  StatutAmende statut, Emprunt emprunt) {
        this.id = id;
        this.montant = montant;
        this.raison = raison;
        this.date = date;
        this.statut = statut;
        this.emprunt = emprunt;
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public double getMontant() { return montant; }
    public void setMontant(double montant) { this.montant = montant; }

    public String getRaison() { return raison; }
    public void setRaison(String raison) { this.raison = raison; }

    public LocalDate getDate() { return date; }
    public void setDate(LocalDate date) { this.date = date; }

    public StatutAmende getStatut() { return statut; }
    public void setStatut(StatutAmende statut) { this.statut = statut; }

    public Emprunt getEmprunt() { return emprunt; }
    public void setEmprunt(Emprunt emprunt) { this.emprunt = emprunt; }

   
    public boolean estPayee() {
        return this.statut == StatutAmende.PAYEE;
    }

    @Override
    public String toString() {
        return "Amende{id=" + id + ", montant=" + montant + " FCFA, statut=" + statut + "}";
    }
}
