package bib.ktz.model;

import bib.ktz.model.enums.EtatExemplaire;

public class Exemplaire {

    private int id;
    private String numero;          
    private EtatExemplaire etat;    
    private Livre livre;            

    public Exemplaire() {}

    public Exemplaire(int id, String numero, EtatExemplaire etat, Livre livre) {
        this.id = id;
        this.numero = numero;
        this.etat = etat;
        this.livre = livre;
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public String getNumero() { return numero; }
    public void setNumero(String numero) { this.numero = numero; }

    public EtatExemplaire getEtat() { return etat; }
    public void setEtat(EtatExemplaire etat) { this.etat = etat; }

    public Livre getLivre() { return livre; }
    public void setLivre(Livre livre) { this.livre = livre; }

    
    public boolean isDisponible() {
        return this.etat == EtatExemplaire.DISPONIBLE;
    }

    @Override
    public String toString() {
        return "Exemplaire{id=" + id + ", numero='" + numero + "', etat=" + etat
                + ", livre=" + (livre != null ? livre.getTitre() : "null") + "}";
    }
}
