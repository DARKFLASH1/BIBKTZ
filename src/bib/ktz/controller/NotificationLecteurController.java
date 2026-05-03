package bib.ktz.controller;

import bib.ktz.model.Notification;
import bib.ktz.model.Utilisateur;
import bib.ktz.service.NotificationService;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.*;

import java.net.URL;
import java.util.List;
import java.util.ResourceBundle;

public class NotificationLecteurController implements Initializable {

    @FXML private TableView<Notification>           tableNotifications;
    @FXML private TableColumn<Notification, String> colType;
    @FXML private TableColumn<Notification, String> colContenu;
    @FXML private TableColumn<Notification, String> colDate;
    @FXML private TableColumn<Notification, String> colStatut;
    @FXML private Label labelNonLues;
    @FXML private Label labelMessage;

    private final NotificationService notifService = new NotificationService();
    private final ObservableList<Notification> listeNotifications = FXCollections.observableArrayList();
    private Utilisateur utilisateurConnecte;

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        configurerColonnes();
        tableNotifications.setItems(listeNotifications);
    }

    public void initialiserAvecUtilisateur(Utilisateur utilisateur) {
        this.utilisateurConnecte = utilisateur;
        chargerNotifications();
    }

    private void configurerColonnes() {
        colType.setCellValueFactory(d ->
            new SimpleStringProperty(d.getValue().getType()));

        colContenu.setCellValueFactory(d ->
            new SimpleStringProperty(d.getValue().getContenu()));

        colDate.setCellValueFactory(d ->
            new SimpleStringProperty(d.getValue().getDate().toString()));

        colStatut.setCellValueFactory(d ->
            new SimpleStringProperty(d.getValue().getStatut().name()));

        // Mettre la ligne en gras si NON_LU
        tableNotifications.setRowFactory(tv -> new TableRow<>() {
            @Override
            protected void updateItem(Notification item, boolean empty) {
                super.updateItem(item, empty);
                if (item == null || empty) {
                    setStyle("");
                } else if ("NON_LU".equals(item.getStatut().name())) {
                    setStyle("-fx-font-weight: bold;");
                } else {
                    setStyle("-fx-font-weight: normal; -fx-opacity: 0.7;");
                }
            }
        });
    }

    private void chargerNotifications() {
        if (utilisateurConnecte == null) return;
        try {
            List<Notification> notifs = notifService.getToutesParUtilisateur(utilisateurConnecte.getId());
            listeNotifications.setAll(notifs);

            int nbNonLues = (int) notifs.stream()
                .filter(n -> "NON_LU".equals(n.getStatut().name()))
                .count();

            labelNonLues.setText(nbNonLues > 0 ? nbNonLues + " non lue(s)" : "");
        } catch (Exception e) {
            afficherMessage("Erreur de chargement : " + e.getMessage(), true);
        }
    }

    @FXML
    private void handleMarquerLue() {
        Notification selectionnee = tableNotifications.getSelectionModel().getSelectedItem();
        if (selectionnee == null) {
            afficherMessage("Sélectionnez une notification.", true);
            return;
        }
        try {
            notifService.marquerCommeLue(selectionnee.getId());
            chargerNotifications();
            afficherMessage("Notification marquée comme lue.", false);
        } catch (Exception e) {
            afficherMessage("Erreur : " + e.getMessage(), true);
        }
    }

    @FXML
    private void handleToutMarquerLu() {
        if (utilisateurConnecte == null) return;
        try {
            notifService.marquerToutesCommeLues(utilisateurConnecte.getId());
            chargerNotifications();
            afficherMessage("Toutes les notifications ont été marquées comme lues.", false);
        } catch (Exception e) {
            afficherMessage("Erreur : " + e.getMessage(), true);
        }
    }

    private void afficherMessage(String msg, boolean erreur) {
        labelMessage.setText(msg);
        labelMessage.setStyle(erreur ? "-fx-text-fill: red;" : "-fx-text-fill: green;");
    }
}
