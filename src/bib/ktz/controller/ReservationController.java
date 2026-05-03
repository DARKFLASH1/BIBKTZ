package bib.ktz.controller;

import bib.ktz.dao.LivreDAO;
import bib.ktz.dao.ReservationDAO;
import bib.ktz.dao.UtilisateurDAO;
import bib.ktz.model.Livre;
import bib.ktz.model.Reservation;
import bib.ktz.model.Utilisateur;
import bib.ktz.model.enums.StatutReservation;
import bib.ktz.util.LivreComboHelper;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.*;
import java.net.URL;
import java.util.List;
import java.time.LocalDate;
import java.util.ResourceBundle;


public class ReservationController implements Initializable {

    // --- Tableau des réservations ---
    @FXML private TableView<Reservation> tableReservations;
    @FXML private TableColumn<Reservation, String> colUtilisateur;
    @FXML private TableColumn<Reservation, String> colLivre;
    @FXML private TableColumn<Reservation, String> colDateReservation;
    @FXML private TableColumn<Reservation, String> colStatut;

    // --- Formulaire de réservation ---
    @FXML private ComboBox<Utilisateur> comboUtilisateur;
    @FXML private ComboBox<Livre> comboLivre;
    @FXML private Label labelDisponibilite; // Affiche si le livre est dispo ou non
    @FXML private Label labelMessage;

    // --- Filtres ---
    @FXML private ComboBox<String> comboFiltreStatut;

    // --- Bouton réservé au bibliothécaire ---
    @FXML private Button btnConfirmer;

    private ReservationDAO reservationDAO = new ReservationDAO();
    private UtilisateurDAO utilisateurDAO = new UtilisateurDAO();
    private LivreDAO livreDAO = new LivreDAO();
    private ObservableList<Reservation> listeReservations = FXCollections.observableArrayList();
    private Utilisateur utilisateurConnecte;

    
    public void initialiserAvecUtilisateur(Utilisateur utilisateur) {
        this.utilisateurConnecte = utilisateur;
        if (utilisateur.isBibliothecaire()) {
            comboUtilisateur.setVisible(true);
            comboUtilisateur.setManaged(true);
        } else {
            comboUtilisateur.setVisible(false);
            comboUtilisateur.setManaged(false);
            comboUtilisateur.setValue(utilisateur);
            // Lecteur : ne peut pas confirmer une réservation
            if (btnConfirmer != null) {
                btnConfirmer.setVisible(false);
                btnConfirmer.setManaged(false);
            }
        }
        chargerReservations();
    }

    @Override
    public void initialize(URL url, ResourceBundle resourceBundle) {
        configurerColonnes();
        tableReservations.setItems(listeReservations);
        chargerDonneesFormulaire();
        configurerFiltres();
        configurerEcouteurComboLivre();
        // Ne pas charger les réservations ici : utilisateurConnecte n'est pas encore connu.
        // Le chargement se fait dans initialiserAvecUtilisateur().
    }

    private void configurerColonnes() {
        colUtilisateur.setCellValueFactory(data ->
            new javafx.beans.property.SimpleStringProperty(
                data.getValue().getUtilisateur().getNomComplet()
            )
        );
        colLivre.setCellValueFactory(data ->
            new javafx.beans.property.SimpleStringProperty(
                data.getValue().getLivre().getTitre()
            )
        );
        colDateReservation.setCellValueFactory(data ->
            new javafx.beans.property.SimpleStringProperty(
                data.getValue().getDateReservation().toString()
            )
        );
        colStatut.setCellValueFactory(data ->
            new javafx.beans.property.SimpleStringProperty(
                data.getValue().getStatut().name()
            )
        );
    }

    private void chargerDonneesFormulaire() {
        try {
            comboUtilisateur.setItems(
                FXCollections.observableArrayList(utilisateurDAO.trouverTous())
            );
            comboLivre.setItems(
                FXCollections.observableArrayList(livreDAO.trouverTous())
            );
            // Afficher uniquement le titre + filtre recherche en temps réel
            LivreComboHelper.configurer(comboLivre, livreDAO);
        } catch (Exception e) {
            afficherMessage("Erreur de chargement : " + e.getMessage(), true);
        }
    }

   
    private void configurerFiltres() {
        ObservableList<String> statuts = FXCollections.observableArrayList("TOUS");
        for (StatutReservation s : StatutReservation.values()) {
            statuts.add(s.name());
        }
        comboFiltreStatut.setItems(statuts);
        comboFiltreStatut.setValue("TOUS");

        // Écouter les changements de filtre et recharger le tableau automatiquement
        comboFiltreStatut.valueProperty().addListener((obs, ancien, nouveau) -> {
            if (nouveau != null) filtrerParStatut(nouveau);
        });
    }

    
    private void configurerEcouteurComboLivre() {
        comboLivre.valueProperty().addListener((obs, ancien, nouveau) -> {
            if (nouveau != null) {
                try {
                    int nbDisponibles = livreDAO.compterExemplairesDisponibles(nouveau.getId());
                    if (nbDisponibles > 0) {
                        labelDisponibilite.setText(nbDisponibles + " exemplaire(s) disponible(s) — "
                                + "Ce livre peut être emprunté directement.");
                        labelDisponibilite.setStyle("-fx-text-fill: green;");
                    } else {
                        labelDisponibilite.setText("Aucun exemplaire disponible — Réservation possible.");
                        labelDisponibilite.setStyle("-fx-text-fill: orange;");
                    }
                } catch (Exception e) {
                    labelDisponibilite.setText("Impossible de vérifier la disponibilité.");
                }
            }
        });
    }

    private void chargerReservations() {
        try {
            List<Reservation> reservations;
            if (utilisateurConnecte != null && !utilisateurConnecte.isBibliothecaire()) {
                // Lecteur : uniquement ses propres réservations
                reservations = reservationDAO.trouverParUtilisateur(utilisateurConnecte.getId());
            } else {
                // Bibliothécaire : toutes les réservations
                reservations = reservationDAO.trouverTous();
            }
            listeReservations.setAll(reservations);
        } catch (Exception e) {
            afficherMessage("Erreur de chargement : " + e.getMessage(), true);
        }
    }

    
    @FXML
    private void handleReserver() {
        // Si étudiant : utiliser l'utilisateur connecté directement
        Utilisateur utilisateur = (utilisateurConnecte != null && !utilisateurConnecte.isBibliothecaire())
            ? utilisateurConnecte
            : comboUtilisateur.getValue();
        Livre livre = comboLivre.getValue();

        if (utilisateur == null || livre == null) {
            afficherMessage("Veuillez sélectionner un utilisateur et un livre.", true);
            return;
        }

        try {
            int nbDisponibles = livreDAO.compterExemplairesDisponibles(livre.getId());
            if (nbDisponibles > 0) {
                afficherMessage("Ce livre est disponible (" + nbDisponibles
                        + " exemplaire(s)). Empruntez-le directement au lieu de le réserver.", true);
                return;
            }
        } catch (Exception e) {
            afficherMessage("Impossible de vérifier la disponibilité : " + e.getMessage(), true);
            return;
        }

        try {
            Reservation reservation = new Reservation(
                0,
                LocalDate.now(),
                StatutReservation.EN_ATTENTE,
                utilisateur,
                livre
            );
            reservationDAO.ajouter(reservation);
            listeReservations.add(reservation);
            afficherMessage("Réservation enregistrée pour " + utilisateur.getNomComplet()
                    + " — " + livre.getTitre(), false);
        } catch (Exception e) {
            afficherMessage("Erreur : " + e.getMessage(), true);
        }
    }

    
    @FXML
    private void handleConfirmer() {
        if (utilisateurConnecte != null && !utilisateurConnecte.isBibliothecaire()) return;
        Reservation selectionne = tableReservations.getSelectionModel().getSelectedItem();
        if (selectionne == null) {
            afficherMessage("Sélectionnez une réservation à confirmer.", true);
            return;
        }
        if (selectionne.getStatut() != StatutReservation.EN_ATTENTE) {
            afficherMessage("Seules les réservations EN_ATTENTE peuvent être confirmées.", true);
            return;
        }

        try {
            reservationDAO.modifierStatut(selectionne.getId(), StatutReservation.CONFIRMEE);
            selectionne.setStatut(StatutReservation.CONFIRMEE);
            tableReservations.refresh();
            afficherMessage("Réservation confirmée. Le lecteur peut venir récupérer son livre.", false);
        } catch (Exception e) {
            afficherMessage("Erreur : " + e.getMessage(), true);
        }
    }

    
    @FXML
    private void handleAnnuler() {
        Reservation selectionne = tableReservations.getSelectionModel().getSelectedItem();
        if (selectionne == null) {
            afficherMessage("Sélectionnez une réservation à annuler.", true);
            return;
        }
        if (selectionne.getStatut() == StatutReservation.CONFIRMEE) {
            afficherMessage("Impossible d'annuler une réservation déjà confirmée.", true);
            return;
        }

        try {
            reservationDAO.modifierStatut(selectionne.getId(), StatutReservation.ANNULEE);
            selectionne.setStatut(StatutReservation.ANNULEE);
            tableReservations.refresh();
            afficherMessage("Réservation annulée.", false);
        } catch (Exception e) {
            afficherMessage("Erreur : " + e.getMessage(), true);
        }
    }

   
    private void filtrerParStatut(String statut) {
        if (statut.equals("TOUS")) {
            tableReservations.setItems(listeReservations);
            return;
        }
        ObservableList<Reservation> filtre = FXCollections.observableArrayList();
        for (Reservation r : listeReservations) {
            if (r.getStatut().name().equals(statut)) {
                filtre.add(r);
            }
        }
        tableReservations.setItems(filtre);
    }

    private void afficherMessage(String message, boolean estErreur) {
        labelMessage.setText(message);
        labelMessage.setStyle(estErreur ? "-fx-text-fill: red;" : "-fx-text-fill: green;");
    }
}
