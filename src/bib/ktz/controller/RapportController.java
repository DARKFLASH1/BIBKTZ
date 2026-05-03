package bib.ktz.controller;

import bib.ktz.dao.AmendeDAO;
import bib.ktz.dao.EmpruntDAO;
import bib.ktz.model.Amende;
import bib.ktz.model.Emprunt;
import bib.ktz.model.enums.StatutAmende;
import bib.ktz.service.ExportService;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.XYChart;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.stage.FileChooser;

import java.io.File;
import java.net.URL;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.ResourceBundle;

public class RapportController implements Initializable {

    // --- Labels de résumé ---
    @FXML private Label labelTotalEmprunts;
    @FXML private Label labelEmpruntsEnCours;
    @FXML private Label labelEmpruntsEnRetard;
    @FXML private Label labelTotalAmendes;        
    @FXML private Label labelAmendesImpayees;     
    // --- Tableau des emprunts en retard ---
    @FXML private TableView<Emprunt> tableRetards;
    @FXML private TableColumn<Emprunt, String> colRetardUtilisateur;
    @FXML private TableColumn<Emprunt, String> colRetardLivre;
    @FXML private TableColumn<Emprunt, String> colRetardDatePrevue;
    @FXML private TableColumn<Emprunt, String> colRetardNbJours;

    // --- Tableau des livres les plus empruntés ---
    @FXML private TableView<Map.Entry<String, Integer>> tableLivresPopulaires;
    @FXML private TableColumn<Map.Entry<String, Integer>, String>  colTitreLivre;
    @FXML private TableColumn<Map.Entry<String, Integer>, Integer> colNbEmprunts;

    // --- Graphique ---
    @FXML private BarChart<String, Number> graphiqueEmprunts;

    @FXML private Label labelMessage;

    // BUG #1 CORRIGÉ : une seule déclaration de chaque service/DAO (suppression du doublon @FXML)
    // BUG #3 CORRIGÉ : @FXML ne doit pas annoter un service — seuls les champs liés au FXML
    //                  (controls, colonnes, labels…) portent cette annotation.
    private final EmpruntDAO    empruntDAO    = new EmpruntDAO();
    private final AmendeDAO     amendeDAO     = new AmendeDAO();
    private final ExportService exportService = new ExportService();

    // ----------------------------------------------------------------

    @Override
    public void initialize(URL url, ResourceBundle resourceBundle) {
        configurerTableauRetards();
        configurerTableauLivresPopulaires();
        chargerToutesLesStatistiques();
    }

    // ================================================================
    //  Configuration des tableaux
    // ================================================================

    private void configurerTableauRetards() {
        colRetardUtilisateur.setCellValueFactory(data ->
            new javafx.beans.property.SimpleStringProperty(
                data.getValue().getUtilisateur().getNomComplet()));
        colRetardLivre.setCellValueFactory(data ->
            new javafx.beans.property.SimpleStringProperty(
                data.getValue().getExemplaire().getLivre().getTitre()));
        colRetardDatePrevue.setCellValueFactory(data ->
            new javafx.beans.property.SimpleStringProperty(
                data.getValue().getDateRetourPrevue().toString()));
        colRetardNbJours.setCellValueFactory(data ->
            new javafx.beans.property.SimpleStringProperty(
                data.getValue().getNbJoursRetard() + " jour(s)"));
    }

    @SuppressWarnings("unchecked")
    private void configurerTableauLivresPopulaires() {
        colTitreLivre.setCellValueFactory(data ->
            new javafx.beans.property.SimpleStringProperty(data.getValue().getKey()));
        colNbEmprunts.setCellValueFactory(data ->
            new javafx.beans.property.SimpleIntegerProperty(data.getValue().getValue()).asObject());
    }

    // ================================================================
    //  Chargement des statistiques
    // ================================================================

    @FXML
    private void chargerToutesLesStatistiques() {
        try {
            List<Emprunt> tousLesEmprunts  = empruntDAO.trouverTous();
            List<Emprunt> empruntsEnRetard  = empruntDAO.trouverEmpruntsEnRetard();

            // --- Stats emprunts ---
            long nbEnCours = tousLesEmprunts.stream()
                    .filter(e -> e.getDateRetourReelle() == null)
                    .count();

            labelTotalEmprunts.setText(String.valueOf(tousLesEmprunts.size()));
            labelEmpruntsEnCours.setText(String.valueOf(nbEnCours));
            labelEmpruntsEnRetard.setText(String.valueOf(empruntsEnRetard.size()));

            if (!empruntsEnRetard.isEmpty()) {
                labelEmpruntsEnRetard.setStyle("-fx-text-fill: red; -fx-font-weight: bold;");
            } else {
                labelEmpruntsEnRetard.setStyle("");
            }

            tableRetards.setItems(FXCollections.observableArrayList(empruntsEnRetard));

            // --- Stats amendes ---
            List<Amende> toutesLesAmendes = amendeDAO.trouverTous();
            long nbAmendesImpayees = toutesLesAmendes.stream()
                    .filter(a -> a.getStatut() == StatutAmende.EN_ATTENTE)
                    .count();

            labelTotalAmendes.setText(String.valueOf(toutesLesAmendes.size()));
            labelAmendesImpayees.setText(String.valueOf(nbAmendesImpayees));

            if (nbAmendesImpayees > 0) {
                labelAmendesImpayees.setStyle("-fx-text-fill: orange; -fx-font-weight: bold;");
            } else {
                labelAmendesImpayees.setStyle("");
            }

            // --- Livres populaires & graphique ---
            chargerLivresPopulaires(tousLesEmprunts);
            construireGraphique(tousLesEmprunts);

            afficherMessage("Statistiques actualisées avec succès.", false);

        } catch (Exception e) {
            afficherMessage("Erreur lors du chargement : " + e.getMessage(), true);
        }
    }

    private void chargerLivresPopulaires(List<Emprunt> tousLesEmprunts) {
        Map<String, Integer> comptage = new HashMap<>();
        for (Emprunt emprunt : tousLesEmprunts) {
            if (emprunt.getExemplaire() != null && emprunt.getExemplaire().getLivre() != null) {
                String titre = emprunt.getExemplaire().getLivre().getTitre();
                comptage.put(titre, comptage.getOrDefault(titre, 0) + 1);
            }
        }
        List<Map.Entry<String, Integer>> classement = comptage.entrySet().stream()
                .sorted((a, b) -> b.getValue() - a.getValue())
                .limit(10)
                .toList();
        tableLivresPopulaires.setItems(FXCollections.observableArrayList(classement));
    }

    private void construireGraphique(List<Emprunt> tousLesEmprunts) {
        graphiqueEmprunts.getData().clear();
        Map<String, Integer> comptage = new HashMap<>();
        for (Emprunt emprunt : tousLesEmprunts) {
            if (emprunt.getExemplaire() != null && emprunt.getExemplaire().getLivre() != null) {
                String titre = emprunt.getExemplaire().getLivre().getTitre();
                comptage.put(titre, comptage.getOrDefault(titre, 0) + 1);
            }
        }
        XYChart.Series<String, Number> serie = new XYChart.Series<>();
        serie.setName("Nombre d'emprunts");
        comptage.entrySet().stream()
                .sorted((a, b) -> b.getValue() - a.getValue())
                .limit(5)
                .forEach(entry -> {
                    String titre = entry.getKey().length() > 20
                            ? entry.getKey().substring(0, 17) + "..."
                            : entry.getKey();
                    serie.getData().add(new XYChart.Data<>(titre, entry.getValue()));
                });
        graphiqueEmprunts.getData().add(serie);
    }

    // ================================================================
    //  Handlers d'export
    // ================================================================

    @FXML
    private void handleExporterPDF() {
        FileChooser fc = new FileChooser();
        fc.setTitle("Enregistrer le rapport PDF — emprunts en retard");
        fc.setInitialFileName("rapport_retards.pdf");
        fc.getExtensionFilters().add(new FileChooser.ExtensionFilter("Fichier PDF", "*.pdf"));
        File fichier = fc.showSaveDialog(labelMessage.getScene().getWindow());
        if (fichier == null) return;
        try {
            exportService.exporterEmpruntsEnRetardPDF(fichier.getAbsolutePath());
            afficherMessage("PDF exporté : " + fichier.getName(), false);
        } catch (Exception e) {
            afficherMessage("Erreur export PDF : " + e.getMessage(), true);
        }
    }

    @FXML
    private void handleExporterExcel() {
        FileChooser fc = new FileChooser();
        fc.setTitle("Enregistrer le rapport Excel — emprunts");
        fc.setInitialFileName("rapport_emprunts.xlsx");
        fc.getExtensionFilters().add(new FileChooser.ExtensionFilter("Fichier Excel", "*.xlsx"));
        File fichier = fc.showSaveDialog(labelMessage.getScene().getWindow());
        if (fichier == null) return;
        try {
            exportService.exporterEmpruntsExcel(fichier.getAbsolutePath());
            afficherMessage("Excel exporté : " + fichier.getName(), false);
        } catch (Exception e) {
            afficherMessage("Erreur export Excel : " + e.getMessage(), true);
        }
    }

    @FXML
    private void handleExporterAmendesPDF() {
        FileChooser fc = new FileChooser();
        fc.setTitle("Enregistrer le rapport PDF — amendes");
        fc.setInitialFileName("rapport_amendes.pdf");
        fc.getExtensionFilters().add(new FileChooser.ExtensionFilter("Fichier PDF", "*.pdf"));
        File fichier = fc.showSaveDialog(labelMessage.getScene().getWindow());
        if (fichier == null) return;
        try {
            exportService.exporterAmendesPDF(fichier.getAbsolutePath());
            afficherMessage("PDF amendes exporté : " + fichier.getName(), false);
        } catch (Exception e) {
            afficherMessage("Erreur export PDF amendes : " + e.getMessage(), true);
        }
    }

    @FXML
    private void handleExporterAmendesExcel() {
        FileChooser fc = new FileChooser();
        fc.setTitle("Enregistrer le rapport Excel — amendes");
        fc.setInitialFileName("rapport_amendes.xlsx");
        fc.getExtensionFilters().add(new FileChooser.ExtensionFilter("Fichier Excel", "*.xlsx"));
        File fichier = fc.showSaveDialog(labelMessage.getScene().getWindow());
        if (fichier == null) return;
        try {
            exportService.exporterAmendesExcel(fichier.getAbsolutePath());
            afficherMessage("Excel amendes exporté : " + fichier.getName(), false);
        } catch (Exception e) {
            afficherMessage("Erreur export Excel amendes : " + e.getMessage(), true);
        }
    }


    private void afficherMessage(String message, boolean estErreur) {
        labelMessage.setText(message);
        labelMessage.setStyle(estErreur ? "-fx-text-fill: red;" : "-fx-text-fill: green;");
    }
}
