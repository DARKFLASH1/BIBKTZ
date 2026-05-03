package bib.ktz.model;

import java.time.LocalDateTime;


public class Historique {

    private int id;
    private LocalDateTime dateMouvement;
    private String type;
    private String description;
    private Utilisateur utilisateur;

    private Emprunt emprunt;
    private Reservation reservation;

    private Integer empruntId;
    private Integer reservationId;
    private Integer livreId;

    public Historique() {}

    public Historique(int id, LocalDateTime dateMouvement, String type, String description,
                      Utilisateur utilisateur, Emprunt emprunt, Reservation reservation) {
        this.id = id;
        this.dateMouvement = dateMouvement;
        this.type = type;
        this.description = description;
        this.utilisateur = utilisateur;
        this.emprunt = emprunt;
        this.reservation = reservation;
    }


    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public LocalDateTime getDateMouvement() { return dateMouvement; }
    public void setDateMouvement(LocalDateTime dateMouvement) { this.dateMouvement = dateMouvement; }

    public String getType() { return type; }
    public void setType(String type) { this.type = type; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public Utilisateur getUtilisateur() { return utilisateur; }
    public void setUtilisateur(Utilisateur utilisateur) { this.utilisateur = utilisateur; }

    public Emprunt getEmprunt() { return emprunt; }
    public void setEmprunt(Emprunt emprunt) {
        this.emprunt = emprunt;
        this.empruntId = (emprunt != null) ? emprunt.getId() : null;
    }

    public Reservation getReservation() { return reservation; }
    public void setReservation(Reservation reservation) {
        this.reservation = reservation;
        this.reservationId = (reservation != null) ? reservation.getId() : null;
    }


    public Integer getEmpruntId() { return empruntId; }
    public void setEmpruntId(Integer empruntId) { this.empruntId = empruntId; }

    public Integer getReservationId() { return reservationId; }
    public void setReservationId(Integer reservationId) { this.reservationId = reservationId; }

    public Integer getLivreId() { return livreId; }
    public void setLivreId(Integer livreId) { this.livreId = livreId; }

    @Override
    public String toString() {
        return "Historique{id=" + id + ", type='" + type + "', date=" + dateMouvement + "}";
    }
}
