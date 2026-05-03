package bib.ktz.service;

import bib.ktz.dao.AbonnementDAO;
import bib.ktz.dao.EmpruntDAO;
import bib.ktz.dao.NotificationDAO;
import bib.ktz.dao.ReservationDAO;
import bib.ktz.dao.UtilisateurDAO;
import bib.ktz.model.Abonnement;
import bib.ktz.model.Emprunt;
import bib.ktz.model.Notification;
import bib.ktz.model.Reservation;
import bib.ktz.model.Utilisateur;
import bib.ktz.model.enums.StatutNotification;

import java.sql.SQLException;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;


public class NotificationService {

    private static final int JOURS_AVANT_RAPPEL     = 3;
    private static final int JOURS_AVANT_EXPIRATION = 5;

    private final EmpruntDAO      empruntDAO;
    private final NotificationDAO notificationDAO;
    private final ReservationDAO  reservationDAO;
    private final AbonnementDAO   abonnementDAO;
    private final UtilisateurDAO  utilisateurDAO;

    public NotificationService() {
        this.empruntDAO      = new EmpruntDAO();
        this.notificationDAO = new NotificationDAO();
        this.reservationDAO  = new ReservationDAO();
        this.abonnementDAO   = new AbonnementDAO();
        this.utilisateurDAO  = new UtilisateurDAO();
    }


    public void verifierEtGenererToutesLesNotifications() {
        verifierRappelsRetour();
        verifierEmpruntsEnRetard();
        verifierReservationsDisponibles();
        verifierExpirationsAbonnements();
    }


    public void verifierRappelsRetour() {
        try {
            LocalDate dateCible = LocalDate.now().plusDays(JOURS_AVANT_RAPPEL);
            List<Emprunt> emprunts = empruntDAO.trouverParDateRetourPrevue(dateCible);
            for (Emprunt e : emprunts) {
                if (!notificationExisteDuJour(e.getUtilisateur().getId(), "RAPPEL_RETOUR")) {
                    String contenu = String.format(
                        "Rappel : vous devez retourner \"%s\" dans %d jour(s) (avant le %s).",
                        e.getExemplaire().getLivre().getTitre(), JOURS_AVANT_RAPPEL, dateCible);
                    creerNotification(e.getUtilisateur().getId(), "RAPPEL_RETOUR", contenu);
                }
            }
        } catch (SQLException ex) {
            System.err.println("Erreur vérification rappels retour : " + ex.getMessage());
        }
    }


    public void verifierEmpruntsEnRetard() {
        try {
            List<Emprunt> enCours = empruntDAO.trouverEnCours();
            for (Emprunt e : enCours) {
                if (e.getDateRetourPrevue().isBefore(LocalDate.now())) {
                    empruntDAO.modifierStatut(e.getId(), "EN_RETARD");
                    long joursRetard = ChronoUnit.DAYS.between(e.getDateRetourPrevue(), LocalDate.now());
                    if (!notificationExisteDuJour(e.getUtilisateur().getId(), "RETARD")) {
                        String contenu = String.format(
                            "RETARD : \"%s\" aurait dû être rendu le %s. Retard de %d jour(s).",
                            e.getExemplaire().getLivre().getTitre(),
                            e.getDateRetourPrevue(), joursRetard);
                        creerNotification(e.getUtilisateur().getId(), "RETARD", contenu);
                    }
                }
            }
        } catch (SQLException ex) {
            System.err.println("Erreur vérification retards : " + ex.getMessage());
        }
    }


    public void notifierReservationDisponible(int utilisateurId, String titreLivre) {
        String contenu = String.format(
            "Bonne nouvelle ! \"%s\" est disponible. Vous avez 48h pour le récupérer.", titreLivre);
        creerNotification(utilisateurId, "RESERVATION_DISPONIBLE", contenu);
    }

    public void verifierReservationsDisponibles() {
        try {
            List<Reservation> confirmees = reservationDAO.trouverParStatut("CONFIRMEE");
            for (Reservation r : confirmees) {
                if (!notificationExisteDuJour(r.getUtilisateur().getId(), "RESERVATION_DISPONIBLE")) {
                    notifierReservationDisponible(r.getUtilisateur().getId(), r.getLivre().getTitre());
                }
            }
        } catch (SQLException ex) {
            System.err.println("Erreur vérification réservations disponibles : " + ex.getMessage());
        }
    }


    public void verifierExpirationsAbonnements() {
        try {
            LocalDate dateCible = LocalDate.now().plusDays(JOURS_AVANT_EXPIRATION);
            List<Abonnement> abonnements = abonnementDAO.trouverExpirantAvant(dateCible);
            for (Abonnement a : abonnements) {
                if (!notificationExisteDuJour(a.getUtilisateur().getId(), "ABONNEMENT_EXPIRE")) {
                    long joursRestants = ChronoUnit.DAYS.between(LocalDate.now(), a.getDateFin());
                    String contenu = String.format(
                        "Votre abonnement \"%s\" expire dans %d jour(s) (le %s).",
                        a.getType(), joursRestants, a.getDateFin());
                    creerNotification(a.getUtilisateur().getId(), "ABONNEMENT_EXPIRE", contenu);
                }
            }
        } catch (SQLException ex) {
            System.err.println("Erreur vérification expirations abonnements : " + ex.getMessage());
        }
    }


    public List<Notification> getNonLues(int utilisateurId) throws SQLException {
        return notificationDAO.trouverNonLuesParUtilisateur(utilisateurId);
    }

    public List<Notification> getToutesParUtilisateur(int utilisateurId) throws SQLException {
        return notificationDAO.trouverParUtilisateur(utilisateurId);
    }

    public void marquerCommeLue(int notificationId) throws SQLException {
        notificationDAO.marquerCommeLue(notificationId);
    }

    public void marquerToutesCommeLues(int utilisateurId) throws SQLException {
        notificationDAO.marquerToutesCommeLues(utilisateurId);
    }

    public int compterNonLues(int utilisateurId) throws SQLException {
        return notificationDAO.compterNonLues(utilisateurId);
    }


    private void creerNotification(int utilisateurId, String type, String contenu) {
        try {
            Utilisateur utilisateur = utilisateurDAO.trouverParId(utilisateurId);
            if (utilisateur == null) return;

            Notification n = new Notification();
            n.setType(type);
            n.setContenu(contenu);
            n.setDate(LocalDate.now());
            n.setStatut(StatutNotification.NON_LU);
            n.setUtilisateur(utilisateur);
            notificationDAO.ajouter(n);
        } catch (SQLException ex) {
            System.err.println("Impossible de créer la notification : " + ex.getMessage());
        }
    }

    private boolean notificationExisteDuJour(int utilisateurId, String type) {
        try {
            return notificationDAO.existeDuJour(utilisateurId, type, LocalDate.now());
        } catch (SQLException ex) {
            return false;
        }
    }
}
