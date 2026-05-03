package bib.ktz.controller;

import bib.ktz.dao.AbonnementDAO;
import bib.ktz.dao.UtilisateurDAO;
import bib.ktz.model.Abonnement;
import bib.ktz.model.Utilisateur;
import bib.ktz.model.enums.StatutAbonnement;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.layout.VBox;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import java.net.URL;
import java.time.LocalDate;
import java.util.ResourceBundle;

public class AbonnementController implements Initializable {

    // --- Tableau des abonnements ---
    @FXML private TableView<Abonnement> tableAbonnements;
    @FXML private TableColumn<Abonnement, String> colUtilisateur;
    @FXML private TableColumn<Abonnement, String> colType;
    @FXML private TableColumn<Abonnement, String> colDateDebut;
    @FXML private TableColumn<Abonnement, String> colDateFin;
    @FXML private TableColumn<Abonnement, String> colStatut;
    @FXML private TableColumn<Abonnement, Double> colMontant;

    // --- Formulaire de création ---
    @FXML private ComboBox<Utilisateur> comboUtilisateur;
    @FXML private ComboBox<String> comboTypeAbonnement;
    @FXML private DatePicker champDateDebut;
    @FXML private DatePicker champDateFin;
    @FXML private TextField champMontant;
    @FXML private Label labelMessage;
    @FXML private Label labelStatutAbonnement; // Affiche si l'abonnement sélectionné est actif

    private AbonnementDAO abonnementDAO = new AbonnementDAO();
    private UtilisateurDAO utilisateurDAO = new UtilisateurDAO();
    private ObservableList<Abonnement> listeAbonnements = FXCollections.observableArrayList();
	@FXML private VBox cardNouvelAbonnement;
	private Utilisateur utilisateurConnecte;

    // Les types d'abonnement et leurs durées en mois
    private static final String[] TYPES_ABONNEMENT = {"MENSUEL", "TRIMESTRIEL", "SEMESTRIEL", "ANNUEL"};
    private static final int[] DUREES_MOIS = {1, 3, 6, 12};

    @Override
    public void initialize(URL url, ResourceBundle resourceBundle) {
        configurerColonnes();
        tableAbonnements.setItems(listeAbonnements);
        chargerDonneesFormulaire();
        configurerCalculDateFin();
        configurerAffichageStatut();
        // Ne pas charger les abonnements ici : le rôle n'est pas encore connu.
        // Le chargement se fait dans initialiserAvecUtilisateur().
    }

    private void configurerColonnes() {
        colUtilisateur.setCellValueFactory(data ->
            new javafx.beans.property.SimpleStringProperty(
                data.getValue().getUtilisateur().getNomComplet()
            )
        );
        colType.setCellValueFactory(new PropertyValueFactory<>("type"));
        colDateDebut.setCellValueFactory(data ->
            new javafx.beans.property.SimpleStringProperty(
                data.getValue().getDateDebut().toString()
            )
        );
        colDateFin.setCellValueFactory(data ->
            new javafx.beans.property.SimpleStringProperty(
                data.getValue().getDateFin().toString()
            )
        );
        colStatut.setCellValueFactory(data ->
            new javafx.beans.property.SimpleStringProperty(
                data.getValue().getStatutPaiement().name()
            )
        );
        colMontant.setCellValueFactory(new PropertyValueFactory<>("montant"));
    }

    private void chargerDonneesFormulaire() {
        try {
            comboUtilisateur.setItems(
                FXCollections.observableArrayList(utilisateurDAO.trouverTous())
            );
        } catch (Exception e) {
            afficherMessage("Erreur de chargement : " + e.getMessage(), true);
        }

        comboTypeAbonnement.setItems(
            FXCollections.observableArrayList(TYPES_ABONNEMENT)
        );

        // Définir la date de début à aujourd'hui par défaut
        champDateDebut.setValue(LocalDate.now());
    }
    public void initialiserAvecUtilisateur(Utilisateur utilisateur) {
        this.utilisateurConnecte = utilisateur;
        boolean estBib = utilisateur.isBibliothecaire();
        if (cardNouvelAbonnement != null) {
            cardNouvelAbonnement.setVisible(estBib);
            cardNouvelAbonnement.setManaged(estBib);
        }
        if (estBib) {
            chargerAbonnements();
        } else {
            chargerAbonnementsParUtilisateur(utilisateur.getId());
        }
    }

    private void chargerAbonnementsParUtilisateur(int utilisateurId) {
        try {
            listeAbonnements.setAll(
                abonnementDAO.trouverTous().stream()
                    .filter(a -> a.getUtilisateur() != null
                              && a.getUtilisateur().getId() == utilisateurId)
                    .collect(java.util.stream.Collectors.toList())
            );
        } catch (Exception e) {
            afficherMessage("Erreur de chargement : " + e.getMessage(), true);
        }
    }

    /*
      Quand le type d'abonnement ou la date de début change, recalcule
      automatiquement la date de fin. C'est ce genre de petite attention
      qui rend une interface vraiment agréable à utiliser.
     */
    private void configurerCalculDateFin() {
        // Écouter les changements de type ET de date de début
        comboTypeAbonnement.valueProperty().addListener((obs, ancien, nouveau) -> calculerDateFin());
        champDateDebut.valueProperty().addListener((obs, ancien, nouveau) -> calculerDateFin());
    }

    private void calculerDateFin() {
        String type = comboTypeAbonnement.getValue();
        LocalDate dateDebut = champDateDebut.getValue();

        if (type == null || dateDebut == null) return;

        // Trouver la durée correspondant au type sélectionné
        for (int i = 0; i < TYPES_ABONNEMENT.length; i++) {
            if (TYPES_ABONNEMENT[i].equals(type)) {
                champDateFin.setValue(dateDebut.plusMonths(DUREES_MOIS[i]));

                // Proposer un montant par défaut selon le type
                double[] tarifs = {2000, 5000, 9000, 15000}; // En FCFA
                champMontant.setText(String.valueOf(tarifs[i]));
                break;
            }
        }
    }

    /*
      Quand on sélectionne un abonnement dans le tableau, affiche
      si l'abonnement est encore actif ou non. Utile pour le bibliothécaire
      qui doit vérifier rapidement le statut d'un lecteur.
     */
    private void configurerAffichageStatut() {
        tableAbonnements.getSelectionModel().selectedItemProperty().addListener(
            (obs, ancien, nouveau) -> {
                if (nouveau != null) {
                    if (nouveau.isActif()) {
                        labelStatutAbonnement.setText("✓ Abonnement actif jusqu'au "
                                + nouveau.getDateFin());
                        labelStatutAbonnement.setStyle("-fx-text-fill: green; -fx-font-weight: bold;");
                    } else {
                        labelStatutAbonnement.setText("✗ Abonnement inactif ou expiré");
                        labelStatutAbonnement.setStyle("-fx-text-fill: red; -fx-font-weight: bold;");
                    }
                }
            }
        );
    }

    private void chargerAbonnements() {
        try {
            listeAbonnements.setAll(abonnementDAO.trouverTous());
        } catch (Exception e) {
            afficherMessage("Erreur de chargement : " + e.getMessage(), true);
        }
    }

    /*
      Crée un nouvel abonnement avec le statut EN_ATTENTE par défaut.
      Le bibliothécaire devra ensuite cliquer sur "Valider paiement"
      pour passer l'abonnement en statut PAYE.
     */
    @FXML
    private void handleCreerAbonnement() {
        if (utilisateurConnecte != null && !utilisateurConnecte.isBibliothecaire()) return;
        if (!formulaireValide()) return;

        Abonnement abonnement = new Abonnement();
        abonnement.setUtilisateur(comboUtilisateur.getValue());
        abonnement.setType(comboTypeAbonnement.getValue());
        abonnement.setDateDebut(champDateDebut.getValue());
        abonnement.setDateFin(champDateFin.getValue());
        abonnement.setStatutPaiement(StatutAbonnement.EN_ATTENTE);
        abonnement.setMontant(Double.parseDouble(champMontant.getText().trim()));

        try {
            abonnementDAO.ajouter(abonnement);
            listeAbonnements.add(abonnement);
            viderFormulaire();
            afficherMessage("Abonnement créé. En attente de paiement.", false);
        } catch (Exception e) {
            afficherMessage("Erreur : " + e.getMessage(), true);
        }
    }

    /*
      Valide le paiement d'un abonnement sélectionné.
      Change le statut de EN_ATTENTE à PAYE, ce qui activera l'abonnement.
     */
    @FXML
    private void handleValiderPaiement() {
        if (utilisateurConnecte != null && !utilisateurConnecte.isBibliothecaire()) return;
        Abonnement selectionne = tableAbonnements.getSelectionModel().getSelectedItem();
        if (selectionne == null) {
            afficherMessage("Sélectionnez un abonnement à valider.", true);
            return;
        }
        if (selectionne.getStatutPaiement() == StatutAbonnement.PAYE) {
            afficherMessage("Cet abonnement est déjà payé.", true);
            return;
        }

        try {
            abonnementDAO.modifierStatut(selectionne.getId(), StatutAbonnement.PAYE);
            selectionne.setStatutPaiement(StatutAbonnement.PAYE);
            tableAbonnements.refresh();
            afficherMessage("Paiement validé ! L'abonnement de "
                    + selectionne.getUtilisateur().getNomComplet() + " est maintenant actif.", false);
        } catch (Exception e) {
            afficherMessage("Erreur : " + e.getMessage(), true);
        }
    }

    /*
      Renouvelle un abonnement expiré en créant un nouvel abonnement
      qui démarre à la date de fin de l'ancien.
     */
    @FXML
    private void handleRenouveler() {
        if (utilisateurConnecte != null && !utilisateurConnecte.isBibliothecaire()) return;
        Abonnement selectionne = tableAbonnements.getSelectionModel().getSelectedItem();
        if (selectionne == null) {
            afficherMessage("Sélectionnez un abonnement à renouveler.", true);
            return;
        }

        // Pré-remplir le formulaire avec les informations du précédent abonnement
        comboUtilisateur.setValue(selectionne.getUtilisateur());
        comboTypeAbonnement.setValue(selectionne.getType());

        // Le renouvellement démarre à la date de fin de l'abonnement actuel
        champDateDebut.setValue(selectionne.getDateFin());

        // La méthode calculerDateFin() sera déclenchée automatiquement
        // par les écouteurs configurés dans configurerCalculDateFin()
        afficherMessage("Formulaire pré-rempli pour le renouvellement. "
                + "Vérifiez les informations et cliquez sur Créer.", false);
    }

    private void viderFormulaire() {
        comboUtilisateur.setValue(null);
        comboTypeAbonnement.setValue(null);
        champDateDebut.setValue(LocalDate.now());
        champDateFin.setValue(null);
        champMontant.clear();
    }

    private boolean formulaireValide() {
        if (comboUtilisateur.getValue() == null) {
            afficherMessage("Sélectionnez un utilisateur.", true);
            return false;
        }
        if (comboTypeAbonnement.getValue() == null) {
            afficherMessage("Sélectionnez un type d'abonnement.", true);
            return false;
        }
        if (champDateDebut.getValue() == null || champDateFin.getValue() == null) {
            afficherMessage("Les dates sont obligatoires.", true);
            return false;
        }
        if (champMontant.getText().trim().isEmpty()) {
            afficherMessage("Le montant est obligatoire.", true);
            return false;
        }
        try {
            Double.parseDouble(champMontant.getText().trim());
        } catch (NumberFormatException e) {
            afficherMessage("Le montant doit être un nombre.", true);
            return false;
        }
        return true;
    }

    private void afficherMessage(String message, boolean estErreur) {
        labelMessage.setText(message);
        labelMessage.setStyle(estErreur ? "-fx-text-fill: red;" : "-fx-text-fill: green;");
    }

}
