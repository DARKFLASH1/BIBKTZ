package bib.ktz.controller;

import bib.ktz.dao.AbonnementDAO;
import bib.ktz.dao.AmendeDAO;
import bib.ktz.model.Abonnement;
import bib.ktz.model.Amende;
import bib.ktz.model.Utilisateur;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.*;

import java.net.URL;
import java.util.List;
import java.util.ResourceBundle;

public class MonAbonnementController implements Initializable {

    // --- Abonnement ---
    @FXML private Label labelStatutAbo;
    @FXML private Label labelTypeAbo;
    @FXML private Label labelDebutAbo;
    @FXML private Label labelFinAbo;
    @FXML private Label labelMontantAbo;

    // --- Amendes ---
    @FXML private TableView<Amende>           tableAmendes;
    @FXML private TableColumn<Amende, String> colMontant;
    @FXML private TableColumn<Amende, String> colRaison;
    @FXML private TableColumn<Amende, String> colDate;
    @FXML private TableColumn<Amende, String> colStatut;
    @FXML private Label labelTotalAmendes;

    private final AbonnementDAO abonnementDAO = new AbonnementDAO();
    private final AmendeDAO     amendeDAO     = new AmendeDAO();
    private final ObservableList<Amende> listeAmendes = FXCollections.observableArrayList();
    private Utilisateur utilisateurConnecte;

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        configurerColonnesAmendes();
        tableAmendes.setItems(listeAmendes);
    }

    public void initialiserAvecUtilisateur(Utilisateur utilisateur) {
        this.utilisateurConnecte = utilisateur;
        chargerAbonnement();
        chargerAmendes();
    }

    private void configurerColonnesAmendes() {
        colMontant.setCellValueFactory(d ->
            new SimpleStringProperty(String.format("%.0f FCFA", d.getValue().getMontant())));
        colRaison.setCellValueFactory(d ->
            new SimpleStringProperty(d.getValue().getRaison() != null ? d.getValue().getRaison() : "—"));
        colDate.setCellValueFactory(d ->
            new SimpleStringProperty(d.getValue().getDate().toString()));
        colStatut.setCellValueFactory(d ->
            new SimpleStringProperty(d.getValue().getStatut().name()));

        // Coloration rouge pour EN_ATTENTE
        colStatut.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) { setText(null); setStyle(""); return; }
                setText(item);
                setStyle("EN_ATTENTE".equals(item)
                    ? "-fx-text-fill: #e74c3c; -fx-font-weight: bold;"
                    : "-fx-text-fill: #27ae60;");
            }
        });
    }

    private void chargerAbonnement() {
        if (utilisateurConnecte == null) return;
        try {
            Abonnement abo = abonnementDAO.trouverAbonnementActif(utilisateurConnecte.getId());
            if (abo != null) {
                labelStatutAbo.setText(abo.isActif()
                    ? "✓ Abonnement actif"
                    : "⚠ Abonnement expiré le " + abo.getDateFin());
                labelStatutAbo.setStyle(abo.isActif()
                    ? "-fx-text-fill: green; -fx-font-weight: bold;"
                    : "-fx-text-fill: orange; -fx-font-weight: bold;");
                labelTypeAbo.setText(abo.getType());
                labelDebutAbo.setText(abo.getDateDebut().toString());
                labelFinAbo.setText(abo.getDateFin().toString());
                labelMontantAbo.setText(String.format("%.0f FCFA", abo.getMontant()));
            } else {
                labelStatutAbo.setText("✗ Aucun abonnement actif — contactez le bibliothécaire.");
                labelStatutAbo.setStyle("-fx-text-fill: #e74c3c; -fx-font-weight: bold;");
                labelTypeAbo.setText("—");
                labelDebutAbo.setText("—");
                labelFinAbo.setText("—");
                labelMontantAbo.setText("—");
            }
        } catch (Exception e) {
            labelStatutAbo.setText("Erreur de chargement : " + e.getMessage());
        }
    }

    private void chargerAmendes() {
        if (utilisateurConnecte == null) return;
        try {
            List<Amende> amendes = amendeDAO.trouverAmendesEnAttente(utilisateurConnecte.getId());
            listeAmendes.setAll(amendes);

            if (amendes.isEmpty()) {
                labelTotalAmendes.setText("");
            } else {
                double total = amendes.stream().mapToDouble(Amende::getMontant).sum();
                labelTotalAmendes.setText(String.format(
                    "⚠ Total dû : %.0f FCFA — Réglez vos amendes à la bibliothèque.", total));
            }
        } catch (Exception e) {
            labelTotalAmendes.setText("Erreur de chargement des amendes.");
        }
    }
}
