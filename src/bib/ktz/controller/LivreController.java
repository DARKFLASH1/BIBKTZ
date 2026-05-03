package bib.ktz.controller;

import bib.ktz.dao.LivreDAO;
import bib.ktz.model.Livre;
import bib.ktz.model.Utilisateur;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import java.net.URL;
import java.sql.SQLException;
import java.util.List;
import java.util.ResourceBundle;

public class LivreController implements Initializable {

    // Éléments du TableView — chaque colonne correspond à un attribut de Livre
    @FXML private TableView<Livre> tableLivres;
    @FXML private TableColumn<Livre, String> colTitre;
    @FXML private TableColumn<Livre, String> colAuteur;
    @FXML private TableColumn<Livre, String> colIsbn;
    @FXML private TableColumn<Livre, String> colCategorie;
    @FXML private TableColumn<Livre, Integer> colAnnee;

    // Champs du formulaire d'ajout/modification
    @FXML private TextField champTitre;
    @FXML private TextField champAuteur;
    @FXML private TextField champIsbn;
    @FXML private TextField champEdition;
    @FXML private TextField champCategorie;
    @FXML private TextField champLangue;
    @FXML private TextField champAnnee;
    @FXML private TextField champRecherche;
    @FXML private Label labelMessage;
    @FXML private VBox panneauFormulaire;  // Le panneau entier du formulaire
    @FXML private HBox panneauBoutons;     // Le HBox contenant Ajouter/Modifier/Supprimer

    private Utilisateur utilisateurConnecte;
    private LivreDAO livreDAO = new LivreDAO();

    // ObservableList est la liste "intelligente" de JavaFX : quand elle change,
    // le TableView se met à jour automatiquement — pas besoin de rafraîchir manuellement
    private ObservableList<Livre> listeLivres = FXCollections.observableArrayList();

    @Override
    public void initialize(URL url, ResourceBundle resourceBundle) {
        // Connecter chaque colonne à l'attribut correspondant dans la classe Livre
        // "titre" ici correspond au getter getTitre() dans ta classe Livre
        colTitre.setCellValueFactory(new PropertyValueFactory<>("titre"));
        colAuteur.setCellValueFactory(new PropertyValueFactory<>("auteur"));
        colIsbn.setCellValueFactory(new PropertyValueFactory<>("isbn"));
        colCategorie.setCellValueFactory(new PropertyValueFactory<>("categorie"));
        colAnnee.setCellValueFactory(new PropertyValueFactory<>("anneePublication"));

        tableLivres.setItems(listeLivres);

        // Quand l'utilisateur clique sur une ligne du tableau,
        // remplir automatiquement le formulaire avec les données de ce livre
        tableLivres.getSelectionModel().selectedItemProperty().addListener(
            (obs, ancienLivre, nouveauLivre) -> {
                if (nouveauLivre != null) remplirFormulaire(nouveauLivre);
            }
        );

        // Charger tous les livres au démarrage
        chargerLivres();
    }
    @FXML
    private void handleAjouterLivre() {
        handleAjouter(); // Déléguer à la vraie méthode
    }

    /*
      Appelé par DashboardController après le chargement du FXML.
      Adapte l'interface selon le rôle : un étudiant ne peut pas modifier le catalogue.
     */
    public void initialiserAvecUtilisateur(Utilisateur utilisateur) {
        this.utilisateurConnecte = utilisateur;
        boolean estBibliothecaire = utilisateur.isBibliothecaire();

        // Cacher le formulaire et les boutons pour les étudiants
        panneauFormulaire.setVisible(estBibliothecaire);
        panneauFormulaire.setManaged(estBibliothecaire);
    }

    private void chargerLivres() {
        try {
            List<Livre> livres = livreDAO.trouverTous();
            listeLivres.setAll(livres); // setAll remplace tout le contenu d'un coup
        } catch (SQLException e) {
            afficherMessage("Erreur lors du chargement des livres : " + e.getMessage(), true);
        }
    }

    @FXML
    private void handleAjouter() {
        if (utilisateurConnecte != null && !utilisateurConnecte.isBibliothecaire()) return;
        if (!formulaireValide()) return;

        Livre livre = construireLivreDepuisFormulaire();
        try {
            livreDAO.ajouter(livre);
            listeLivres.add(livre); // Met à jour le tableau instantanément
            viderFormulaire();
            afficherMessage("Livre ajouté avec succès !", false);
        } catch (SQLException e) {
            afficherMessage("Erreur lors de l'ajout : " + e.getMessage(), true);
        }
    }

    @FXML
    private void handleModifier() {
        if (utilisateurConnecte != null && !utilisateurConnecte.isBibliothecaire()) return;
        Livre livreSelectionne = tableLivres.getSelectionModel().getSelectedItem();
        if (livreSelectionne == null) {
            afficherMessage("Sélectionnez un livre à modifier.", true);
            return;
        }

        // Mettre à jour l'objet sélectionné avec les nouvelles valeurs du formulaire
        livreSelectionne.setTitre(champTitre.getText());
        livreSelectionne.setAuteur(champAuteur.getText());
        livreSelectionne.setIsbn(champIsbn.getText());
        livreSelectionne.setCategorie(champCategorie.getText());

        try {
            livreDAO.modifier(livreSelectionne);
            tableLivres.refresh(); // Forcer le rafraîchissement du tableau
            afficherMessage("Livre modifié avec succès !", false);
        } catch (SQLException e) {
            afficherMessage("Erreur lors de la modification : " + e.getMessage(), true);
        }
    }

    @FXML
    private void handleSupprimer() {
        if (utilisateurConnecte != null && !utilisateurConnecte.isBibliothecaire()) return;
        Livre livreSelectionne = tableLivres.getSelectionModel().getSelectedItem();
        if (livreSelectionne == null) {
            afficherMessage("Sélectionnez un livre à supprimer.", true);
            return;
        }

        // Demander confirmation avant suppression — bonne pratique UX
        Alert confirmation = new Alert(Alert.AlertType.CONFIRMATION);
        confirmation.setTitle("Confirmation de suppression");
        confirmation.setContentText("Supprimer '" + livreSelectionne.getTitre() + "' ?");

        confirmation.showAndWait().ifPresent(reponse -> {
            if (reponse == ButtonType.OK) {
                try {
                    livreDAO.supprimer(livreSelectionne.getId());
                    listeLivres.remove(livreSelectionne);
                    viderFormulaire();
                    afficherMessage("Livre supprimé.", false);
                } catch (SQLException e) {
                    afficherMessage("Erreur lors de la suppression : " + e.getMessage(), true);
                }
            }
        });
    }

    @FXML
    private void handleRechercher() {
        String motCle = champRecherche.getText().trim();
        if (motCle.isEmpty()) {
            chargerLivres(); // Si la recherche est vide, recharger tout
            return;
        }
        try {
            List<Livre> resultats = livreDAO.rechercherParMotCle(motCle);
            listeLivres.setAll(resultats);
            afficherMessage(resultats.size() + " résultat(s) trouvé(s).", false);
        } catch (SQLException e) {
            afficherMessage("Erreur de recherche : " + e.getMessage(), true);
        }
    }

    // --- Méthodes utilitaires privées ---

    private void remplirFormulaire(Livre livre) {
        champTitre.setText(livre.getTitre());
        champAuteur.setText(livre.getAuteur());
        champIsbn.setText(livre.getIsbn());
        champEdition.setText(livre.getEdition());
        champCategorie.setText(livre.getCategorie());
        champLangue.setText(livre.getLangue());
        champAnnee.setText(String.valueOf(livre.getAnneePublication()));
    }

    private void viderFormulaire() {
        champTitre.clear();
        champAuteur.clear();
        champIsbn.clear();
        champEdition.clear();
        champCategorie.clear();
        champLangue.clear();
        champAnnee.clear();
    }

    private Livre construireLivreDepuisFormulaire() {
        return new Livre(
            0, // L'id sera généré par MySQL
            champTitre.getText().trim(),
            champAuteur.getText().trim(),
            champEdition.getText().trim(),
            champIsbn.getText().trim(),
            champCategorie.getText().trim(),
            champLangue.getText().trim(),
            Integer.parseInt(champAnnee.getText().trim())
        );
    }

    private boolean formulaireValide() {
        if (champTitre.getText().trim().isEmpty() || champAuteur.getText().trim().isEmpty() || champAnnee.getText().trim().isEmpty()) {
            afficherMessage("Le titre et l'auteur et la date sont obligatoires.", true);
            return false;
        }
        try {
			Integer.parseInt(champAnnee.getText().trim());
		} catch (NumberFormatException e) {
			afficherMessage("L'année de publication doit être un nombre.", true);
			return false;
		}
        return true;
    }

    private void afficherMessage(String message, boolean estErreur) {
        labelMessage.setText(message);
        // Rouge pour les erreurs, vert pour les succès
        labelMessage.setStyle(estErreur ? "-fx-text-fill: red;" : "-fx-text-fill: green;");
    }
}