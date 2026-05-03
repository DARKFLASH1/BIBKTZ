package bib.ktz.controller;

import bib.ktz.model.Utilisateur;
import bib.ktz.service.UtilisateurService;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.stage.Stage;

public class LoginController {

    // @FXML connecte cette variable Java à l'élément portant le même
    // fx:id dans le fichier login.fxml que tu créeras dans Scene Builder
    @FXML private TextField champIdentifiant;
    @FXML private PasswordField champMotDePasse;
    @FXML private Label labelErreur;

    // Le service fait le vrai travail — le controller se contente d'appeler
    private UtilisateurService utilisateurService = new UtilisateurService();

    @FXML
    private void handleConnexion() {
        String identifiant = champIdentifiant.getText().trim();
        String motDePasse = champMotDePasse.getText();

        // Validation simple avant d'appeler le service
        if (identifiant.isEmpty() || motDePasse.isEmpty()) {
            labelErreur.setText("Veuillez remplir tous les champs.");
            return;
        }

        try {
            Utilisateur utilisateur = utilisateurService.connecter(identifiant, motDePasse);

            if (utilisateur != null) {
                // Connexion réussie → on redirige selon le rôle
                labelErreur.setText(""); // Effacer les erreurs précédentes
                ouvrirDashboard(utilisateur);
            } else {
                labelErreur.setText("Identifiant ou mot de passe incorrect.");
                champMotDePasse.clear(); // Effacer le mot de passe pour resaisie
            }

        } catch (Exception e) {
            labelErreur.setText("Erreur de connexion : " + e.getMessage());
        }
    }

    /*
     Ouvre le tableau de bord adapté au rôle de l'utilisateur.
     Un bibliothécaire voit toutes les fonctionnalités.
     Un lecteur voit uniquement ses emprunts et réservations.
     */
    private void ouvrirDashboard(Utilisateur utilisateur) {
        try {
            // On choisit le bon fichier FXML selon le rôle
            String fxmlFichier = utilisateur.isBibliothecaire()
                    ? "/fxml/dashboard_admin.fxml"
                    : "/fxml/dashboard_lecteur.fxml";

            FXMLLoader loader = new FXMLLoader(getClass().getResource(fxmlFichier));
            Stage stage = (Stage) champIdentifiant.getScene().getWindow();
            Scene dashboardScene = new Scene(loader.load());
            dashboardScene.getStylesheets().add(
                getClass().getResource("/application/application.css").toExternalForm()
            );
            stage.setScene(dashboardScene);

            // Passer l'utilisateur connecté au dashboard pour personnaliser l'affichage
            DashboardController dashController = loader.getController();
            dashController.initialiserAvecUtilisateur(utilisateur);

            stage.setTitle("Bibliothèque - " + utilisateur.getNomComplet());
            stage.show();

        } catch (Exception e) {
            labelErreur.setText("Impossible d'ouvrir le tableau de bord : " + e.getMessage());
        }
    }
}