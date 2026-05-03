package bib.ktz.model;

import bib.ktz.model.enums.StatutNotification;
import java.time.LocalDate;

public class Notification {

    private int id;
    private String type;                    
    private String contenu;                
    private LocalDate date;
    private StatutNotification statut;      
    private Utilisateur utilisateur;        

    public Notification() {}
    
    public Notification(int id, String type, String contenu, LocalDate date,
                        StatutNotification statut, Utilisateur utilisateur) {
        this.id = id;
        this.type = type;
        this.contenu = contenu;
        this.date = date;
        this.statut = statut;
        this.utilisateur = utilisateur;
    }


    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public String getType() { return type; }
    public void setType(String type) { this.type = type; }

    public String getContenu() { return contenu; }
    public void setContenu(String contenu) { this.contenu = contenu; }

    public LocalDate getDate() { return date; }
    public void setDate(LocalDate date) { this.date = date; }

    public StatutNotification getStatut() { return statut; }
    public void setStatut(StatutNotification statut) { this.statut = statut; }

    public Utilisateur getUtilisateur() { return utilisateur; }
    public void setUtilisateur(Utilisateur utilisateur) { this.utilisateur = utilisateur; }

    @Override
    public String toString() {
        return "Notification{id=" + id + ", type='" + type + "', statut=" + statut + "}";
    }
}
