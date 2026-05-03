package bib.ktz.model;

import java.math.BigDecimal;
import java.time.LocalDate;


public class Paiement {

    private int id;
    // CORRECTION : double → BigDecimal
    private BigDecimal montant;
    private String statut;
    private String methodePaiement;
    private LocalDate datePaiement;
    private Abonnement abonnement;
    private Amende amende;

    public Paiement() {}

    public Paiement(int id, BigDecimal montant, String statut, String methodePaiement,
                    LocalDate datePaiement, Abonnement abonnement) {
        this.id = id;
        this.montant = montant;
        this.statut = statut;
        this.methodePaiement = methodePaiement;
        this.datePaiement = datePaiement;
        this.abonnement = abonnement;
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public BigDecimal getMontant() { return montant; }
    public void setMontant(BigDecimal montant) { this.montant = montant; }

    public void setMontant(double montant) {
        this.montant = BigDecimal.valueOf(montant);
    }

    public String getStatut() { return statut; }
    public void setStatut(String statut) { this.statut = statut; }

    public String getMethodePaiement() { return methodePaiement; }
    public void setMethodePaiement(String methodePaiement) { this.methodePaiement = methodePaiement; }

    public LocalDate getDatePaiement() { return datePaiement; }
    public void setDatePaiement(LocalDate datePaiement) { this.datePaiement = datePaiement; }

    public Abonnement getAbonnement() { return abonnement; }
    public void setAbonnement(Abonnement abonnement) { this.abonnement = abonnement; }

    public Amende getAmende() { return amende; }
    public void setAmende(Amende amende) { this.amende = amende; }

    @Override
    public String toString() {
        return "Paiement{id=" + id + ", montant=" + montant + " FCFA, methode='" + methodePaiement + "'}";
    }
}
