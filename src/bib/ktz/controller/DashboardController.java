package bib.ktz.controller;

import bib.ktz.dao.EmpruntDAO;
import bib.ktz.dao.LivreDAO;
import bib.ktz.dao.ReservationDAO;
import bib.ktz.dao.UtilisateurDAO;
import bib.ktz.model.Emprunt;
import bib.ktz.model.Utilisateur;
import bib.ktz.service.EmpruntService;
import bib.ktz.service.NotificationService;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.BorderPane;
import javafx.stage.Stage;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;

public class DashboardController {

    // ── Topbar ──
    @FXML private Label labelBienvenue;
    @FXML private Label labelNbEmprunts;
    @FXML private Label labelNbRetards;

    // ── Zone centrale ──
    @FXML private BorderPane panneauPrincipal;

    // ── KPI cards ──
    @FXML private Label kpiTotalLivres;
    @FXML private Label kpiLivresSubtitle;
    @FXML private Label kpiEmpruntsActifs;
    @FXML private Label kpiEmpruntsSubtitle;
    @FXML private Label kpiRetards;
    @FXML private Label kpiRetardsSubtitle;
    @FXML private Label kpiReservations;
    @FXML private Label kpiReservSubtitle;
    @FXML private Label kpiUtilisateurs;
    @FXML private Label kpiUtilSubtitle;

    // ── Tableau retards ──
    @FXML private TableView<Emprunt>          tableRetardsDash;
    @FXML private TableColumn<Emprunt,String> colRetardUser;
    @FXML private TableColumn<Emprunt,String> colRetardLivre;
    @FXML private TableColumn<Emprunt,String> colRetardDate;
    @FXML private TableColumn<Emprunt,String> colRetardJours;

    // ── Tableau emprunts en cours ──
    @FXML private TableView<Emprunt>          tableEmpruntsDash;
    @FXML private TableColumn<Emprunt,String> colEmpUser;
    @FXML private TableColumn<Emprunt,String> colEmpLivre;
    @FXML private TableColumn<Emprunt,String> colEmpDebut;
    @FXML private TableColumn<Emprunt,String> colEmpRetour;
    @FXML private TableColumn<Emprunt,String> colEmpStatut;

    // ── Alertes & date ──
    @FXML private Label labelDateJour;
    @FXML private Label labelAlerte1;
    @FXML private Label labelAlerte2;
    @FXML private Label labelAlerte3;

    // ── DAOs & Services ──
    private final EmpruntService      empruntService      = new EmpruntService();
    private final NotificationService notificationService = new NotificationService();
    private final EmpruntDAO        empruntDAO        = new EmpruntDAO();
    private final LivreDAO          livreDAO          = new LivreDAO();
    private final UtilisateurDAO    utilisateurDAO    = new UtilisateurDAO();
    private final ReservationDAO    reservationDAO    = new ReservationDAO();

    private Utilisateur utilisateurConnecte;

    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    /* ─────────────────────────────────────────────────────────
       Initialisation après connexion
    ───────────────────────────────────────────────────────── */
    public void initialiserAvecUtilisateur(Utilisateur utilisateur) {
        this.utilisateurConnecte = utilisateur;
        labelBienvenue.setText("Bienvenue, " + utilisateur.getNomComplet() + " !");

        verifierRetards();
        if (!utilisateur.isBibliothecaire()) {
            genererNotificationsLecteur();
        }
        chargerStatistiques();
        configurerTableaux();
        chargerDonneesDashboard();
    }

    /* ─────────────────────────────────────────────────────────
       Vérification des retards au démarrage
    ───────────────────────────────────────────────────────── */
    private void verifierRetards() {
        if (!utilisateurConnecte.isBibliothecaire()) return;
        try {
            empruntService.verifierEtMettreAJourRetards();
        } catch (Exception e) {
            System.err.println("Erreur vérification retards : " + e.getMessage());
        }
    }

    private void genererNotificationsLecteur() {
        try {
            notificationService.verifierEtGenererToutesLesNotifications();
        } catch (Exception e) {
            System.err.println("Erreur génération notifications : " + e.getMessage());
        }
    }

    /* ─────────────────────────────────────────────────────────
       Chargement des KPI + topbar
    ───────────────────────────────────────────────────────── */
    private void chargerStatistiques() {
        try {
            boolean estBibliothecaire = utilisateurConnecte.isBibliothecaire();
            int uid = utilisateurConnecte.getId();

            // Topbar — emprunts en cours et retards selon le rôle
            List<Emprunt> empruntsActifs = estBibliothecaire
                    ? empruntDAO.trouverEnCours()
                    : empruntDAO.trouverEnCoursParUtilisateur(uid);
            List<Emprunt> empruntsRetard = estBibliothecaire
                    ? empruntDAO.trouverEnRetard()
                    : empruntDAO.trouverEnRetardParUtilisateur(uid);

            labelNbEmprunts.setText("Emprunts en cours : " + empruntsActifs.size());
            if (!empruntsRetard.isEmpty()) {
                labelNbRetards.setText("⚠ " + empruntsRetard.size() + " en retard");
            } else {
                labelNbRetards.setText("");
            }

            // KPI — date
            if (labelDateJour != null) {
                labelDateJour.setText(LocalDate.now()
                    .format(DateTimeFormatter.ofPattern("EEEE d MMMM yyyy",
                            java.util.Locale.FRENCH)));
            }

            // KPI — livres (global pour tout le monde : c'est le catalogue)
            if (kpiTotalLivres != null) {
                int nbLivres = livreDAO.trouverTous().size();
                kpiTotalLivres.setText(String.valueOf(nbLivres));
                kpiLivresSubtitle.setText(nbLivres > 1 ? "titres au catalogue" : "titre au catalogue");
            }

            // KPI — emprunts actifs (filtrés)
            if (kpiEmpruntsActifs != null) {
                kpiEmpruntsActifs.setText(String.valueOf(empruntsActifs.size()));
                kpiEmpruntsSubtitle.setText(empruntsActifs.size() > 1 ? "emprunts en cours" : "emprunt en cours");
            }

            // KPI — retards (filtrés)
            if (kpiRetards != null) {
                kpiRetards.setText(String.valueOf(empruntsRetard.size()));
                kpiRetardsSubtitle.setText(empruntsRetard.isEmpty() ? "aucun retard ✓" : "à régulariser");
            }

            // KPI — réservations (filtrées pour lecteur)
            if (kpiReservations != null) {
                int nbResv = estBibliothecaire
                        ? reservationDAO.trouverParStatut("EN_ATTENTE").size()
                        : reservationDAO.trouverParUtilisateur(uid).size();
                kpiReservations.setText(String.valueOf(nbResv));
                kpiReservSubtitle.setText("en attente");
            }

            // KPI — utilisateurs (visible seulement pour bibliothécaire)
            if (kpiUtilisateurs != null) {
                if (estBibliothecaire) {
                    int nbUsers = utilisateurDAO.trouverTous().size();
                    kpiUtilisateurs.setText(String.valueOf(nbUsers));
                    kpiUtilSubtitle.setText(nbUsers > 1 ? "comptes enregistrés" : "compte enregistré");
                } else {
                    kpiUtilisateurs.setText("—");
                    kpiUtilSubtitle.setText("");
                }
            }

            afficherAlertes(empruntsRetard.size(), estBibliothecaire);

        } catch (Exception e) {
            System.err.println("Erreur chargement statistiques : " + e.getMessage());
        }
    }

    private void afficherAlertes(int nbRetards, boolean estBibliothecaire) {
        if (labelAlerte1 == null) return;
        if (nbRetards > 0) {
            labelAlerte1.setText(estBibliothecaire
                ? "⚠ " + nbRetards + " emprunt(s) en retard à traiter"
                : "⚠ Vous avez " + nbRetards + " emprunt(s) en retard");
        } else {
            labelAlerte1.setText("");
        }
        try {
            if (estBibliothecaire) {
                int nbResv = reservationDAO.trouverParStatut("EN_ATTENTE").size();
                labelAlerte2.setText(nbResv > 0 ? "🔖 " + nbResv + " réservation(s) en attente" : "");
            } else {
                int nbResv = reservationDAO.trouverParUtilisateur(utilisateurConnecte.getId()).size();
                labelAlerte2.setText(nbResv > 0 ? "🔖 Vous avez " + nbResv + " réservation(s)" : "");
            }
            labelAlerte3.setText("✓ Système opérationnel");
        } catch (Exception e) {
            labelAlerte2.setText("");
            labelAlerte3.setText("");
        }
    }

    /* ─────────────────────────────────────────────────────────
       Configuration des colonnes des tableaux du dashboard
    ───────────────────────────────────────────────────────── */
    private void configurerTableaux() {
        if (tableRetardsDash == null || tableEmpruntsDash == null) return;

        // Tableau retards
        colRetardUser.setCellValueFactory(c -> {
            Utilisateur u = c.getValue().getUtilisateur();
            return new SimpleStringProperty(u != null ? u.getNomComplet() : "—");
        });
        colRetardLivre.setCellValueFactory(c -> {
            try {
                return new SimpleStringProperty(
                    c.getValue().getExemplaire() != null &&
                    c.getValue().getExemplaire().getLivre() != null
                        ? c.getValue().getExemplaire().getLivre().getTitre() : "—");
            } catch (Exception e) { return new SimpleStringProperty("—"); }
        });
        colRetardDate.setCellValueFactory(c -> {
            LocalDate d = c.getValue().getDateRetourPrevue();
            return new SimpleStringProperty(d != null ? d.format(FMT) : "—");
        });
        colRetardJours.setCellValueFactory(c -> {
            LocalDate d = c.getValue().getDateRetourPrevue();
            if (d == null) return new SimpleStringProperty("—");
            long jours = java.time.temporal.ChronoUnit.DAYS.between(d, LocalDate.now());
            return new SimpleStringProperty(jours > 0 ? jours + " j" : "0 j");
        });

        // Tableau emprunts en cours
        colEmpUser.setCellValueFactory(c -> {
            Utilisateur u = c.getValue().getUtilisateur();
            return new SimpleStringProperty(u != null ? u.getNomComplet() : "—");
        });
        colEmpLivre.setCellValueFactory(c -> {
            try {
                return new SimpleStringProperty(
                    c.getValue().getExemplaire() != null &&
                    c.getValue().getExemplaire().getLivre() != null
                        ? c.getValue().getExemplaire().getLivre().getTitre() : "—");
            } catch (Exception e) { return new SimpleStringProperty("—"); }
        });
        colEmpDebut.setCellValueFactory(c -> {
            LocalDate d = c.getValue().getDateDebut();
            return new SimpleStringProperty(d != null ? d.format(FMT) : "—");
        });
        colEmpRetour.setCellValueFactory(c -> {
            LocalDate d = c.getValue().getDateRetourPrevue();
            return new SimpleStringProperty(d != null ? d.format(FMT) : "—");
        });
        colEmpStatut.setCellValueFactory(c ->
            new SimpleStringProperty(c.getValue().getStatut() != null
                ? c.getValue().getStatut().toString() : "—")
        );
    }

    /* ─────────────────────────────────────────────────────────
       Chargement des données dans les tableaux
    ───────────────────────────────────────────────────────── */
    private void chargerDonneesDashboard() {
        if (tableRetardsDash == null) return;
        try {
            boolean estBibliothecaire = utilisateurConnecte.isBibliothecaire();
            int uid = utilisateurConnecte.getId();

            List<Emprunt> retards = estBibliothecaire
                    ? empruntDAO.trouverEnRetard()
                    : empruntDAO.trouverEnRetardParUtilisateur(uid);
            tableRetardsDash.setItems(FXCollections.observableArrayList(retards));

            List<Emprunt> enCours = estBibliothecaire
                    ? empruntDAO.trouverEnCours()
                    : empruntDAO.trouverEnCoursParUtilisateur(uid);
            tableEmpruntsDash.setItems(FXCollections.observableArrayList(enCours));
        } catch (Exception e) {
            System.err.println("Erreur chargement tableaux dashboard : " + e.getMessage());
        }
    }

    /* ─────────────────────────────────────────────────────────
       Navigation
    ───────────────────────────────────────────────────────── */
    @FXML
    private void afficherDashboard() {
        try {
            String fxml = utilisateurConnecte.isBibliothecaire()
                    ? "/fxml/dashboard_admin.fxml"
                    : "/fxml/dashboard_lecteur.fxml";
            FXMLLoader loader = new FXMLLoader(getClass().getResource(fxml));
            Stage stage = (Stage) panneauPrincipal.getScene().getWindow();
            Scene scene = new Scene(loader.load(), stage.getWidth(), stage.getHeight());
            // Ré-appliquer la feuille de style CSS à la nouvelle scène
            scene.getStylesheets().add(
                getClass().getResource("/application/application.css").toExternalForm()
            );
            stage.setScene(scene);
            DashboardController ctrl = loader.getController();
            ctrl.initialiserAvecUtilisateur(utilisateurConnecte);
        } catch (Exception e) {
            System.err.println("Erreur afficherDashboard : " + e.getMessage());
        }
    }

    @FXML
    private void ouvrirGestionLivres() {
        chargerEcranDansPanel("/fxml/livres.fxml");
    }

    @FXML
    private void ouvrirGestionEmprunts() {
        chargerEcranDansPanel("/fxml/emprunts.fxml");
    }

    @FXML
    private void ouvrirGestionUtilisateurs() {
        if (!utilisateurConnecte.isBibliothecaire()) {
            System.out.println("Accès refusé");
            return;
        }
        chargerEcranDansPanel("/fxml/utilisateurs.fxml");
    }

    @FXML
    private void ouvrirGestionReservations() {
        chargerEcranDansPanel("/fxml/reservations.fxml");
    }

    @FXML
    private void ouvrirNotifications() {
        chargerEcranDansPanel("/fxml/notifications_lecteur.fxml");
    }

    @FXML
    private void ouvrirMonAbonnement() {
        chargerEcranDansPanel("/fxml/mon_abonnement.fxml");
    }

    @FXML
    private void ouvrirRechercheAvancee() {
        chargerEcranDansPanel("/fxml/recherche.fxml");
    }

    @FXML
    private void ouvrirGestionAbonnements() {
        chargerEcranDansPanel("/fxml/abonnements.fxml");
    }

    @FXML
    private void ouvrirRapports() {
        chargerEcranDansPanel("/fxml/rapports.fxml");
    }

    @FXML
    private void seDeconnecter() {
        try {
            Stage stage = (Stage) panneauPrincipal.getScene().getWindow();
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/application/login.fxml"));
            Scene scene = new Scene(loader.load());
            scene.getStylesheets().add(
                getClass().getResource("/application/application.css").toExternalForm()
            );
            stage.setScene(scene);
            stage.setTitle("Bibliothèque - Connexion");
        } catch (Exception e) {
            System.err.println("Erreur lors de la déconnexion : " + e.getMessage());
        }
    }

    private void chargerEcranDansPanel(String cheminFxml) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource(cheminFxml));
            panneauPrincipal.setCenter(loader.load());

            Object controller = loader.getController();
            if (controller instanceof LivreController) {
                ((LivreController) controller).initialiserAvecUtilisateur(utilisateurConnecte);
            } else if (controller instanceof EmpruntController) {
                ((EmpruntController) controller).initialiserAvecUtilisateur(utilisateurConnecte);
            } else if (controller instanceof ReservationController) {
                ((ReservationController) controller).initialiserAvecUtilisateur(utilisateurConnecte);
            } else if (controller instanceof NotificationLecteurController) {
                ((NotificationLecteurController) controller).initialiserAvecUtilisateur(utilisateurConnecte);
            } else if (controller instanceof MonAbonnementController) {
                ((MonAbonnementController) controller).initialiserAvecUtilisateur(utilisateurConnecte);
            } else if (controller instanceof AbonnementController) {
                ((AbonnementController) controller).initialiserAvecUtilisateur(utilisateurConnecte);
            }
        } catch (Exception e) {
            System.err.println("Impossible de charger " + cheminFxml + " : " + e.getMessage());
        }
    }
}
