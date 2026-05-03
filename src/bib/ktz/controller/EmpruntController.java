package bib.ktz.controller;

import bib.ktz.dao.LivreDAO;
import bib.ktz.dao.UtilisateurDAO;
import bib.ktz.model.*;
import bib.ktz.service.EmpruntService;
import bib.ktz.util.LivreComboHelper;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.VBox;
import java.net.URL;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.ResourceBundle;

public class EmpruntController implements Initializable {

    // Tableau des emprunts en cours
    @FXML private TableView<Emprunt> tableEmprunts;
    @FXML private TableColumn<Emprunt, String> colUtilisateur;
    @FXML private TableColumn<Emprunt, String> colLivre;
    @FXML private TableColumn<Emprunt, String> colDateDebut;
    @FXML private TableColumn<Emprunt, String> colDateRetour;
    @FXML private TableColumn<Emprunt, String> colStatut;

    // Cards formulaire (masquées pour le lecteur)
    @FXML private VBox cardNouvelEmprunt;
    @FXML private VBox cardRetour;

    // Formulaire de nouvel emprunt
    @FXML private ComboBox<Utilisateur> comboUtilisateur;
    @FXML private ComboBox<Livre> comboLivre;
    @FXML private TextField champDuree;
    @FXML private Label labelMessage;
    @FXML private Label labelAmende;

    private EmpruntService empruntService = new EmpruntService();
    private UtilisateurDAO utilisateurDAO = new UtilisateurDAO();
    private LivreDAO livreDAO = new LivreDAO();
    private ObservableList<Emprunt> listeEmprunts = FXCollections.observableArrayList();
    private Utilisateur utilisateurConnecte;

    /**
     * Appelé par DashboardController. Si c'est un étudiant, on cache le combo
     * utilisateur et on le pré-sélectionne automatiquement sur lui-même.
     */
    public void initialiserAvecUtilisateur(Utilisateur utilisateur) {
        this.utilisateurConnecte = utilisateur;
        if (utilisateur.isBibliothecaire()) {
            // Bibliothécaire : tout visible
            comboUtilisateur.setVisible(true);
            comboUtilisateur.setManaged(true);
        } else {
            // Lecteur : masquer le formulaire emprunt et le bouton retour
            comboUtilisateur.setVisible(false);
            comboUtilisateur.setManaged(false);
            comboUtilisateur.setValue(utilisateur);

            if (cardNouvelEmprunt != null) {
                cardNouvelEmprunt.setVisible(false);
                cardNouvelEmprunt.setManaged(false);
            }
            if (cardRetour != null) {
                cardRetour.setVisible(false);
                cardRetour.setManaged(false);
            }

            // Remplacer la colonne "Utilisateur" par "Jours restants" pour le lecteur
            colUtilisateur.setText("Jours restants");
            colUtilisateur.setCellValueFactory(data -> {
                LocalDate retourPrevu = data.getValue().getDateRetourPrevue();
                long jours = ChronoUnit.DAYS.between(LocalDate.now(), retourPrevu);
                String texte = jours >= 0 ? "+" + jours + " j" : jours + " j (retard)";
                return new javafx.beans.property.SimpleStringProperty(texte);
            });
            colUtilisateur.setCellFactory(col -> new javafx.scene.control.TableCell<>() {
                @Override
                protected void updateItem(String item, boolean empty) {
                    super.updateItem(item, empty);
                    if (empty || item == null) { setText(null); setStyle(""); return; }
                    setText(item);
                    setStyle(item.contains("retard")
                        ? "-fx-text-fill: #e74c3c; -fx-font-weight: bold;"
                        : "-fx-text-fill: #27ae60; -fx-font-weight: bold;");
                }
            });
        }
        chargerEmprunts();
    }

    @Override
    public void initialize(URL url, ResourceBundle resourceBundle) {
        configurerColonnes();
        tableEmprunts.setItems(listeEmprunts);
        chargerDonneesFormulaire();
        // Ne pas charger les emprunts ici : utilisateurConnecte n'est pas encore connu.
        // Le chargement se fait dans initialiserAvecUtilisateur().
    }

    private void configurerColonnes() {
        // Pour les colonnes qui affichent des données d'objets imbriqués,
        // on utilise une CellValueFactory personnalisée avec une lambda
        colUtilisateur.setCellValueFactory(data ->
            new javafx.beans.property.SimpleStringProperty(
                data.getValue().getUtilisateur().getNomComplet()
            )
        );
        colLivre.setCellValueFactory(data ->
            new javafx.beans.property.SimpleStringProperty(
                data.getValue().getExemplaire().getLivre().getTitre()
            )
        );
        colDateDebut.setCellValueFactory(data ->
            new javafx.beans.property.SimpleStringProperty(
                data.getValue().getDateDebut().toString()
            )
        );
        colDateRetour.setCellValueFactory(data ->
            new javafx.beans.property.SimpleStringProperty(
                data.getValue().getDateRetourPrevue().toString()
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
            afficherMessage("Erreur chargement données : " + e.getMessage(), true);
        }
    }

    private void chargerEmprunts() {
        try {
            // Si l'utilisateur connecté est bibliothécaire → afficher tous les emprunts (id=0)
            // Sinon → afficher uniquement ses propres emprunts
            int id = (utilisateurConnecte != null && !utilisateurConnecte.isBibliothecaire())
                    ? utilisateurConnecte.getId()
                    : 0;
            List<Emprunt> emprunts = empruntService.getEmpruntsEnCours(id);
            listeEmprunts.setAll(emprunts);
        } catch (Exception e) {
            afficherMessage("Erreur chargement emprunts : " + e.getMessage(), true);
        }
    }

    @FXML
    private void handleNouvelEmprunt() {
        if (utilisateurConnecte != null && !utilisateurConnecte.isBibliothecaire()) return;
        Utilisateur utilisateur = comboUtilisateur.getValue();
        Livre livre = comboLivre.getValue();
        String dureeTexte = champDuree.getText().trim();

        if (utilisateur == null || livre == null || dureeTexte.isEmpty()) {
            afficherMessage("Veuillez sélectionner un utilisateur, un livre et une durée.", true);
            return;
        }

        try {
            int duree = Integer.parseInt(dureeTexte);
            Emprunt emprunt = empruntService.emprunterLivre(utilisateur, livre, duree);
            listeEmprunts.add(emprunt);
            afficherMessage("Emprunt enregistré jusqu'au " + emprunt.getDateRetourPrevue(), false);
        } catch (NumberFormatException e) {
            afficherMessage("La durée doit être un nombre entier.", true);
        } catch (Exception e) {
            // Le service renvoie des messages métier clairs (abonnement expiré, pas d'exemplaire...)
            afficherMessage(e.getMessage(), true);
        }
    }

    @FXML
    private void handleRetour() {
        if (utilisateurConnecte != null && !utilisateurConnecte.isBibliothecaire()) return;
        Emprunt empruntSelectionne = tableEmprunts.getSelectionModel().getSelectedItem();
        if (empruntSelectionne == null) {
            afficherMessage("Sélectionnez un emprunt dans le tableau.", true);
            return;
        }

        try {
            Amende amende = empruntService.retournerLivre(empruntSelectionne.getId());
            listeEmprunts.remove(empruntSelectionne);

            if (amende != null) {
                // Afficher l'amende en rouge pour alerter le bibliothécaire
                labelAmende.setText("⚠ Amende générée : " + amende.getMontant()
                        + " FCFA — " + amende.getRaison());
                labelAmende.setStyle("-fx-text-fill: red; -fx-font-weight: bold;");
            } else {
                labelAmende.setText("Retour effectué sans retard.");
                labelAmende.setStyle("-fx-text-fill: green;");
            }
        } catch (Exception e) {
            afficherMessage("Erreur lors du retour : " + e.getMessage(), true);
        }
    }

    private void afficherMessage(String message, boolean estErreur) {
        labelMessage.setText(message);
        labelMessage.setStyle(estErreur ? "-fx-text-fill: red;" : "-fx-text-fill: green;");
    }
}