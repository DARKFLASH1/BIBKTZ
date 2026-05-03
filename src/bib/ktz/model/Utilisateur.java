package bib.ktz.model;

import bib.ktz.model.enums.Role;
import java.time.LocalDate;

public class Utilisateur {

    private int id;
    private String nom;
    private String prenom;
    private LocalDate dateNaissance; 
    private String sexe;
    private String email;
    private String identifiant;     
    private String contact;         
    private String motDePasse;      
    private Role role;              

    public Utilisateur() {}

    public Utilisateur(int id, String nom, String prenom, LocalDate dateNaissance,
                       String sexe, String email, String identifiant,
                       String contact, String motDePasse, Role role) {
        this.id = id;
        this.nom = nom;
        this.prenom = prenom;
        this.dateNaissance = dateNaissance;
        this.sexe = sexe;
        this.email = email;
        this.identifiant = identifiant;
        this.contact = contact;
        this.motDePasse = motDePasse;
        this.role = role;
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public String getNom() { return nom; }
    public void setNom(String nom) { this.nom = nom; }

    public String getPrenom() { return prenom; }
    public void setPrenom(String prenom) { this.prenom = prenom; }

    public LocalDate getDateNaissance() { return dateNaissance; }
    public void setDateNaissance(LocalDate dateNaissance) { this.dateNaissance = dateNaissance; }

    public String getSexe() { return sexe; }
    public void setSexe(String sexe) { this.sexe = sexe; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getIdentifiant() { return identifiant; }
    public void setIdentifiant(String identifiant) { this.identifiant = identifiant; }

    public String getContact() { return contact; }
    public void setContact(String contact) { this.contact = contact; }

    public String getMotDePasse() { return motDePasse; }
    public void setMotDePasse(String motDePasse) { this.motDePasse = motDePasse; }

    public Role getRole() { return role; }
    public void setRole(Role role) { this.role = role; }


    public String getNomComplet() {
        return prenom + " " + nom;
    }


    public boolean isBibliothecaire() {
        return this.role == Role.BIBLIOTHECAIRE;
    }

    @Override
    public String toString() {
        return "Utilisateur{id=" + id + ", nom=" + nom + ", prenom=" + prenom
                + ", role=" + role + "}";
    }
}
