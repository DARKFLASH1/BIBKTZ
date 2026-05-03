package bib.ktz.controller;

import bib.ktz.model.Utilisateur;
import bib.ktz.model.enums.Role;
import bib.ktz.service.UtilisateurService;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import java.net.URL;
import java.time.LocalDate;
import java.util.ResourceBundle;


public class UtilisateurController implements Initializable {

    // --- Éléments du TableView ---
    @FXML private TableView<Utilisateur> tableUtilisateurs;
    @FXML private TableColumn<Utilisateur, String> colNom;
    @FXML private TableColumn<Utilisateur, String> colPrenom;
    @FXML private TableColumn<Utilisateur, String> colIdentifiant;
    @FXML private TableColumn<Utilisateur, String> colEmail;
    @FXML private TableColumn<Utilisateur, String> colRole;
    @FXML private TableColumn<Utilisateur, String> colContact;

    // --- Champs du formulaire ---
    @FXML private TextField champNom;
    @FXML private TextField champPrenom;
    @FXML private ComboBox<String> comboSexe;
    @FXML private TextField champIdentifiant;
    @FXML private TextField champEmail;
    @FXML private TextField champContact;
    @FXML private PasswordField champMotDePasse;
    @FXML private DatePicker champDateNaissance;
    @FXML private ComboBox<Role> comboRole;
    @FXML private TextField champRecherche;
    @FXML private Label labelMessage;

    private UtilisateurService utilisateurService = new UtilisateurService();
    private ObservableList<Utilisateur> listeUtilisateurs = FXCollections.observableArrayList();

    @Override
    public void initialize(URL url, ResourceBundle resourceBundle) {
        // Configurer les colonnes du tableau
        colNom.setCellValueFactory(new PropertyValueFactory<>("nom"));
        colPrenom.setCellValueFactory(new PropertyValueFactory<>("prenom"));
        colIdentifiant.setCellValueFactory(new PropertyValueFactory<>("identifiant"));
        colEmail.setCellValueFactory(new PropertyValueFactory<>("email"));
        colContact.setCellValueFactory(new PropertyValueFactory<>("contact"));

        // Pour la colonne Role, on affiche le nom de l'enum en texte lisible
        colRole.setCellValueFactory(data ->
            new javafx.beans.property.SimpleStringProperty(
                data.getValue().getRole().name()
            )
        );

        // Remplir le ComboBox avec toutes les valeurs possibles de l'enum Role.
        // Role.values() retourne un tableau de toutes les constantes de l'enum.
        comboRole.setItems(FXCollections.observableArrayList(Role.values()));
        comboSexe.setItems(FXCollections.observableArrayList("masculin", "féminin"));
        tableUtilisateurs.setItems(listeUtilisateurs);

        // Quand on clique sur une ligne, remplir le formulaire avec ses données
        tableUtilisateurs.getSelectionModel().selectedItemProperty().addListener(
            (obs, ancien, nouveau) -> {
                if (nouveau != null) remplirFormulaire(nouveau);
            }
        );

        chargerUtilisateurs();
    }

    private void chargerUtilisateurs() {
        try {
            listeUtilisateurs.setAll(utilisateurService.getTousLesUtilisateurs());
        } catch (Exception e) {
            afficherMessage("Erreur de chargement : " + e.getMessage(), true);
        }
    }


    @FXML
    private void handleCreerCompte() {
        // Validation visuelle : vérifier que les champs obligatoires sont remplis
        if (!formulaireValide()) return;

        // Construire l'objet Utilisateur à partir des champs du formulaire
        Utilisateur nouvelUtilisateur = new Utilisateur();
        nouvelUtilisateur.setNom(champNom.getText().trim());
        nouvelUtilisateur.setPrenom(champPrenom.getText().trim());
        nouvelUtilisateur.setSexe(comboSexe.getValue());
        nouvelUtilisateur.setIdentifiant(champIdentifiant.getText().trim());
        nouvelUtilisateur.setEmail(champEmail.getText().trim());
        nouvelUtilisateur.setContact(champContact.getText().trim());
        nouvelUtilisateur.setDateNaissance(champDateNaissance.getValue());
        nouvelUtilisateur.setRole(comboRole.getValue());

        // On passe le mot de passe brut séparément : le Service le hashera
        String motDePasseBrut = champMotDePasse.getText();

        try {
            Utilisateur cree = utilisateurService.creerCompte(nouvelUtilisateur, motDePasseBrut);
            listeUtilisateurs.add(cree);
            viderFormulaire();
            afficherMessage("Compte créé avec succès pour " + cree.getNomComplet() + " !", false);
        } catch (Exception e) {
            // Le Service renvoie des messages clairs (email invalide, mot de passe trop court...)
            afficherMessage(e.getMessage(), true);
        }
    }

    
    @FXML
    private void handleModifier() {
        Utilisateur selectionne = tableUtilisateurs.getSelectionModel().getSelectedItem();
        if (selectionne == null) {
            afficherMessage("Veuillez sélectionner un utilisateur à modifier.", true);
            return;
        }

        // Mettre à jour l'objet avec les nouvelles valeurs saisies
        selectionne.setNom(champNom.getText().trim());
        selectionne.setPrenom(champPrenom.getText().trim());
        selectionne.setEmail(champEmail.getText().trim());
        selectionne.setContact(champContact.getText().trim());
        selectionne.setRole(comboRole.getValue());
        if (champDateNaissance.getValue() != null) {
            selectionne.setDateNaissance(champDateNaissance.getValue());
        }

        try {
            utilisateurService.modifierUtilisateur(selectionne);
            tableUtilisateurs.refresh();
            afficherMessage("Utilisateur modifié avec succès.", false);
        } catch (Exception e) {
            afficherMessage("Erreur lors de la modification : " + e.getMessage(), true);
        }
    }

    
    @FXML
    private void handleSupprimer() {
        Utilisateur selectionne = tableUtilisateurs.getSelectionModel().getSelectedItem();
        if (selectionne == null) {
            afficherMessage("Veuillez sélectionner un utilisateur à supprimer.", true);
            return;
        }

        // Ne pas permettre de supprimer un bibliothécaire par erreur
        if (selectionne.isBibliothecaire()) {
            afficherMessage("Impossible de supprimer un compte bibliothécaire.", true);
            return;
        }

        Alert confirmation = new Alert(Alert.AlertType.CONFIRMATION);
        confirmation.setTitle("Confirmation");
        confirmation.setHeaderText("Supprimer " + selectionne.getNomComplet() + " ?");
        confirmation.setContentText("Cette action est irréversible.");

        confirmation.showAndWait().ifPresent(reponse -> {
            if (reponse == ButtonType.OK) {
                try {
                    utilisateurService.supprimerUtilisateur(selectionne.getId());
                    listeUtilisateurs.remove(selectionne);
                    viderFormulaire();
                    afficherMessage("Utilisateur supprimé.", false);
                } catch (Exception e) {
                    afficherMessage("Erreur : " + e.getMessage(), true);
                }
            }
        });
    }

    
    @FXML
    private void handleRechercher() {
        String motCle = champRecherche.getText().trim().toLowerCase();
        if (motCle.isEmpty()) {
            chargerUtilisateurs();
            return;
        }

        // Filtrage côté Java (sans nouvelle requête SQL) en parcourant la liste existante
        ObservableList<Utilisateur> resultats = FXCollections.observableArrayList();
        for (Utilisateur u : listeUtilisateurs) {
            if (u.getNom().toLowerCase().contains(motCle)
                    || u.getPrenom().toLowerCase().contains(motCle)
                    || u.getIdentifiant().toLowerCase().contains(motCle)) {
                resultats.add(u);
            }
        }
        tableUtilisateurs.setItems(resultats);
        afficherMessage(resultats.size() + " résultat(s) trouvé(s).", false);
    }

    // --- Méthodes utilitaires privées ---

    private void remplirFormulaire(Utilisateur utilisateur) {
        champNom.setText(utilisateur.getNom());
        champPrenom.setText(utilisateur.getPrenom());
        comboSexe.setValue(utilisateur.getSexe());
        champIdentifiant.setText(utilisateur.getIdentifiant());
        champEmail.setText(utilisateur.getEmail());
        champContact.setText(utilisateur.getContact());
        champDateNaissance.setValue(utilisateur.getDateNaissance());
        comboRole.setValue(utilisateur.getRole());
        champMotDePasse.clear(); // On ne pré-remplit jamais le mot de passe
    }

    private void viderFormulaire() {
        champNom.clear();
        champPrenom.clear();
        comboSexe.setValue(null);
        champIdentifiant.clear();
        champEmail.clear();
        champContact.clear();
        champMotDePasse.clear();
        champDateNaissance.setValue(null);
        comboRole.setValue(null);
    }

    private boolean formulaireValide() {
        if (champNom.getText().trim().isEmpty()) {
            afficherMessage("Le nom est obligatoire.", true);
            return false;
        }
        if (champPrenom.getText().trim().isEmpty()) {
            afficherMessage("Le prénom est obligatoire.", true);
            return false;
        }
        if (comboSexe.getValue() == null) {
            afficherMessage("Veuillez sélectionner un sexe.", true);
            return false;
        }
        if (champIdentifiant.getText().trim().isEmpty()) {
            afficherMessage("L'identifiant est obligatoire.", true);
            return false;
        }
        if (champMotDePasse.getText().length() < 6) {
            afficherMessage("Le mot de passe doit contenir au moins 6 caractères.", true);
            return false;
        }
        if (comboRole.getValue() == null) {
            afficherMessage("Veuillez sélectionner un rôle.", true);
            return false;
        }
        if (champDateNaissance.getValue() == null) {
            afficherMessage("La date de naissance est obligatoire.", true);
            return false;
        }
        return true;
    }

    private void afficherMessage(String message, boolean estErreur) {
        labelMessage.setText(message);
        labelMessage.setStyle(estErreur ? "-fx-text-fill: red;" : "-fx-text-fill: green;");
    }
}
