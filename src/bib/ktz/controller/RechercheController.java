package bib.ktz.controller;

import bib.ktz.dao.LivreDAO;
import bib.ktz.model.Livre;
import bib.ktz.service.RechercheService;
import bib.ktz.service.RechercheService.FiltreRecherche;

import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.*;

import java.net.URL;
import java.util.List;
import java.util.ResourceBundle;


public class RechercheController implements Initializable {

    @FXML private TextField            champMotCle;
    @FXML private ComboBox<String>     comboCategorie;
    @FXML private ComboBox<String>     comboLangue;
    @FXML private TextField            champAnneeMin;
    @FXML private TextField            champAnneeMax;
    @FXML private CheckBox             checkDisponible;

    @FXML private TableView<Livre>             tableResultats;
    @FXML private TableColumn<Livre, String>   colTitre;
    @FXML private TableColumn<Livre, String>   colAuteur;
    @FXML private TableColumn<Livre, String>   colCategorie;
    @FXML private TableColumn<Livre, String>   colLangue;
    @FXML private TableColumn<Livre, String>   colAnnee;
    @FXML private TableColumn<Livre, String>   colDisponibles;

    @FXML private Label labelResultats;
    @FXML private Label labelStatut;

    private final RechercheService rechercheService = new RechercheService();
    private final LivreDAO         livreDAO         = new LivreDAO();

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        configurerColonnes();
        chargerFiltres();
        handleRechercher();
    }

    private void configurerColonnes() {
        colTitre.setCellValueFactory(    c -> new SimpleStringProperty(c.getValue().getTitre()));
        colAuteur.setCellValueFactory(   c -> new SimpleStringProperty(c.getValue().getAuteur()));
        colCategorie.setCellValueFactory(c -> new SimpleStringProperty(
            c.getValue().getCategorie() != null ? c.getValue().getCategorie() : "—"));
        colLangue.setCellValueFactory(   c -> new SimpleStringProperty(
            c.getValue().getLangue() != null ? c.getValue().getLangue() : "—"));
        colAnnee.setCellValueFactory(    c -> new SimpleStringProperty(
            c.getValue().getAnneePublication() > 0
                ? String.valueOf(c.getValue().getAnneePublication()) : "—"));

        colDisponibles.setCellValueFactory(c -> {
            try {
                int dispo = livreDAO.compterExemplairesDisponibles(c.getValue().getId());
                return new SimpleStringProperty(dispo > 0 ? "✔ " + dispo : "✘ 0");
            } catch (Exception e) {
                return new SimpleStringProperty("?");
            }
        });

        // Coloration verte/rouge selon disponibilité
        colDisponibles.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null); setStyle("");
                } else {
                    setText(item);
                    setStyle(item.startsWith("✔")
                        ? "-fx-text-fill: #27ae60; -fx-font-weight: bold;"
                        : "-fx-text-fill: #e74c3c;");
                }
            }
        });
    }

    private void chargerFiltres() {
        try {
            List<String> categories = rechercheService.getCategories();
            categories.add(0, "");
            comboCategorie.setItems(FXCollections.observableArrayList(categories));

            List<String> langues = rechercheService.getLangues();
            langues.add(0, "");
            comboLangue.setItems(FXCollections.observableArrayList(langues));
        } catch (Exception e) {
            afficherErreur("Impossible de charger les filtres : " + e.getMessage());
        }
    }

    @FXML
    public void handleRechercher() {
        labelStatut.setText("");
        try {
            FiltreRecherche filtre = construireFiltreDepuisUI();
            List<Livre> resultats  = rechercheService.rechercher(filtre);
            tableResultats.setItems(FXCollections.observableArrayList(resultats));
            labelResultats.setText(resultats.size() + " livre(s) trouvé(s).");
        } catch (NumberFormatException ex) {
            afficherErreur("Les années doivent être des nombres entiers (ex : 2000).");
        } catch (Exception ex) {
            afficherErreur("Erreur lors de la recherche : " + ex.getMessage());
        }
    }

    @FXML
    public void handleReinitialiser() {
        champMotCle.clear();
        comboCategorie.setValue(null);
        comboLangue.setValue(null);
        champAnneeMin.clear();
        champAnneeMax.clear();
        checkDisponible.setSelected(false);
        labelStatut.setText("");
        handleRechercher();
    }

    private FiltreRecherche construireFiltreDepuisUI() {
        FiltreRecherche f = new FiltreRecherche();
        String motCle = champMotCle.getText();
        if (motCle != null && !motCle.isBlank()) f.setMotCle(motCle);
        String cat = comboCategorie.getValue();
        if (cat != null && !cat.isBlank()) f.setCategorie(cat);
        String langue = comboLangue.getValue();
        if (langue != null && !langue.isBlank()) f.setLangue(langue);
        String anneeMinStr = champAnneeMin.getText();
        if (anneeMinStr != null && !anneeMinStr.isBlank())
            f.setAnneeMin(Integer.parseInt(anneeMinStr.trim()));
        String anneeMaxStr = champAnneeMax.getText();
        if (anneeMaxStr != null && !anneeMaxStr.isBlank())
            f.setAnneeMax(Integer.parseInt(anneeMaxStr.trim()));
        f.setDisponibleSeulement(checkDisponible.isSelected());
        return f;
    }

    private void afficherErreur(String message) {
        labelStatut.setText(message);
        labelStatut.setStyle("-fx-text-fill: #e74c3c;");
    }
}
