package application;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.stage.Stage;
import javafx.scene.Scene;
import javafx.scene.Parent;
import bib.ktz.dao.DatabaseConnection;

public class Main extends Application {

    @Override
    public void start(Stage primaryStage) {
        try {
            // Charger l ecran de login depuis le fichier FXML
            Parent root = FXMLLoader.load(getClass().getResource("/application/login.fxml"));
            Scene scene = new Scene(root, 600, 400);
            scene.getStylesheets().add(
                getClass().getResource("/application/application.css").toExternalForm()
            );
            primaryStage.setTitle("Gestion de Bibliothèque");
            primaryStage.setScene(scene);
            primaryStage.show();

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    @Override
    public void stop() {
        // Fermer proprement la connexion BDD quand on quitte l application
        DatabaseConnection.getInstance().fermer();
    }

    public static void main(String[] args) {
        launch(args);
    }
}