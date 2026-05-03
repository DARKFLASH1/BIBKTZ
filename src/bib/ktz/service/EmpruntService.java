package bib.ktz.service;

import bib.ktz.dao.*;
import bib.ktz.model.*;
import bib.ktz.model.enums.*;
import java.time.LocalDate;
import java.util.List;


public class EmpruntService {

    // Le service a accès à plusieurs DAO pour coordonner les opérations
    private EmpruntDAO empruntDAO;
    private ExemplaireDAO exemplaireDAO;
    private NotificationDAO notificationDAO;
    private AmendeDAO amendeDAO;
    private AbonnementDAO abonnementDAO;
    private ReservationDAO reservationDAO;

    public EmpruntService() {
        this.empruntDAO = new EmpruntDAO();
        this.exemplaireDAO = new ExemplaireDAO();
        this.notificationDAO = new NotificationDAO();
        this.amendeDAO = new AmendeDAO();
        this.abonnementDAO = new AbonnementDAO();
        this.reservationDAO = new ReservationDAO();
    }

    
    public Emprunt emprunterLivre(Utilisateur utilisateur, Livre livre, int dureeJours)
            throws Exception {

        if (dureeJours < 1 || dureeJours > 30) {
            throw new Exception("La durée d'emprunt doit être comprise entre 1 et 30 jours.");
        }

        // Vérification de la cohérence des réservations
        List<Reservation> reservationsActives = reservationDAO.trouverActivesParLivre(livre.getId());
        if (!reservationsActives.isEmpty()) {
            boolean aUneReservationConfirmee = reservationsActives.stream()
                .anyMatch(r -> r.getUtilisateur().getId() == utilisateur.getId() 
                            && r.getStatut() == StatutReservation.CONFIRMEE);
            
            if (!aUneReservationConfirmee && !utilisateur.isBibliothecaire()) {
                throw new Exception("Ce livre est réservé par un autre lecteur. "
                        + "Priorité aux réservations existantes.");
            }
        }

        if (!utilisateur.isBibliothecaire()) {
            Abonnement abonnement = abonnementDAO.trouverAbonnementActif(utilisateur.getId());
            if (abonnement == null) {
                throw new Exception("L'utilisateur " + utilisateur.getNomComplet()
                        + " n'a pas d'abonnement actif. Veuillez renouveler votre abonnement.");
            }
        }

        Exemplaire exemplaire = exemplaireDAO.trouverExemplaireDisponible(livre.getId());
        if (exemplaire == null) {
            throw new Exception("Aucun exemplaire du livre '" + livre.getTitre()
                    + "' n'est disponible actuellement. Vous pouvez le réserver.");
        }

        List<Emprunt> empruntsEnCours = empruntDAO.trouverEmpruntsEnCours(utilisateur.getId());
        if (empruntsEnCours.size() >= 5) {
            throw new Exception("Vous avez atteint le maximum de 5 emprunts simultanés. "
                    + "Retournez un livre avant d'en emprunter un nouveau.");
        }

        LocalDate dateDebut = LocalDate.now();
        LocalDate dateRetourPrevue = dateDebut.plusDays(dureeJours);

        Emprunt emprunt = new Emprunt(0, dateDebut, dateRetourPrevue, null,
                StatutEmprunt.EN_COURS, utilisateur, exemplaire);
        empruntDAO.ajouter(emprunt);

        exemplaireDAO.modifierEtat(exemplaire.getId(), EtatExemplaire.EMPRUNTE);

        // Si l'emprunt est lié à une réservation, on la marque comme terminée (ici on l'annule/supprime logiquement)
        for (Reservation r : reservationsActives) {
            if (r.getUtilisateur().getId() == utilisateur.getId()) {
                reservationDAO.modifierStatut(r.getId(), StatutReservation.ANNULEE);
            }
        }

        return emprunt;
    }

    public Amende retournerLivre(int empruntId) throws Exception {
        Emprunt emprunt = empruntDAO.trouverParId(empruntId);
        if (emprunt == null) {
            throw new Exception("Emprunt introuvable avec l'id : " + empruntId);
        }

        LocalDate dateRetourReelle = LocalDate.now();
        Amende amendeGeneree = null;

        StatutEmprunt statutFinal = emprunt.estEnRetard()
                ? StatutEmprunt.EN_RETARD
                : StatutEmprunt.RETOURNE;

        empruntDAO.retournerLivre(empruntId, dateRetourReelle, statutFinal);

        exemplaireDAO.modifierEtat(emprunt.getExemplaire().getId(), EtatExemplaire.DISPONIBLE);

        // --- GESTION DE LA COHÉRENCE DES RÉSERVATIONS ---
        // Lorsqu'un livre est rendu, on vérifie s'il y a une réservation en attente
        Reservation prochaineResv = reservationDAO.trouverPremiereEnAttenteParLivre(
                emprunt.getExemplaire().getLivre().getId());
        
        if (prochaineResv != null) {
            // Automatiquement confirmer la réservation et notifier le lecteur
            reservationDAO.modifierStatut(prochaineResv.getId(), StatutReservation.CONFIRMEE);
            
            Notification notifResv = new Notification(
                0,
                "RESERVATION_DISPONIBLE",
                "Bonne nouvelle ! Le livre '" + emprunt.getExemplaire().getLivre().getTitre() 
                + "' est maintenant disponible suite à un retour. Vous avez 48h pour le récupérer.",
                LocalDate.now(),
                StatutNotification.NON_LU,
                prochaineResv.getUtilisateur()
            );
            notificationDAO.ajouter(notifResv);
        }

        if (emprunt.estEnRetard()) {
            double montant = emprunt.calculerAmende();
            amendeGeneree = new Amende(
                0,
                montant,
                "Retard de " + emprunt.getNbJoursRetard() + " jour(s)",
                dateRetourReelle,
                StatutAmende.EN_ATTENTE,
                emprunt
            );
            amendeDAO.ajouter(amendeGeneree);

            Notification notif = new Notification(
                0,
                "AMENDE",
                "Une amende de " + montant + " FCFA vous a été appliquée pour retard de retour.",
                LocalDate.now(),
                StatutNotification.NON_LU,
                emprunt.getUtilisateur()
            );
            notificationDAO.ajouter(notif);
        }

        return amendeGeneree;
    }

    public void verifierEtMettreAJourRetards() throws Exception {
        List<Emprunt> empruntsEnRetard = empruntDAO.trouverEmpruntsEnRetard();
        for (Emprunt emprunt : empruntsEnRetard) {
            empruntDAO.retournerLivre(emprunt.getId(),
                    emprunt.getDateRetourPrevue(), StatutEmprunt.EN_RETARD);

            Notification notif = new Notification(
                0,
                "RETARD",
                "Rappel : vous avez " + emprunt.getNbJoursRetard()
                        + " jour(s) de retard pour '" + emprunt.getExemplaire().getLivre().getTitre() + "'.",
                LocalDate.now(),
                StatutNotification.NON_LU,
                emprunt.getUtilisateur()
            );
            notificationDAO.ajouter(notif);
        }
    }

    public List<Emprunt> getEmpruntsEnCours(int utilisateurId) throws Exception {
        if (utilisateurId == 0) {
            return empruntDAO.trouverEnCours(); // 0 = tous les utilisateurs (bibliothécaire)
        }
        // Lecteur : retourner EN_COURS + EN_RETARD pour ne pas masquer les retards
        return empruntDAO.trouverEnCoursOuRetardParUtilisateur(utilisateurId);
    }
}
