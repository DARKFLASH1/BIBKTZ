package bib.ktz.util;

import bib.ktz.dao.LivreDAO;
import bib.ktz.model.Livre;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.scene.control.ComboBox;
import javafx.scene.control.ListCell;
import javafx.scene.control.TextField;
import javafx.util.StringConverter;

import java.util.List;

/**
 * Configure un ComboBox<Livre> pour :
 *  - afficher uniquement le titre du livre (plus le toString() brut)
 *  - filtrer la liste en temps réel selon les lettres tapées par l'utilisateur
 *
 * Usage :
 *   LivreComboHelper.configurer(comboLivre, livreDAO);
 */
public class LivreComboHelper {

    /**
     * Point d'entrée unique. À appeler après setItems().
     */
    public static void configurer(ComboBox<Livre> combo, LivreDAO livreDAO) {
        appliquerAffichageTitre(combo);
        appliquerFiltreRecherche(combo, livreDAO);
    }

    // ── Affichage titre seul ──────────────────────────────────────────────────

    private static void appliquerAffichageTitre(ComboBox<Livre> combo) {

        // Cellule dans la liste déroulante
        combo.setCellFactory(lv -> new ListCell<>() {
            @Override
            protected void updateItem(Livre livre, boolean empty) {
                super.updateItem(livre, empty);
                setText((empty || livre == null) ? null : livre.getTitre());
            }
        });

        // Cellule dans le bouton fermé (valeur sélectionnée)
        combo.setButtonCell(new ListCell<>() {
            @Override
            protected void updateItem(Livre livre, boolean empty) {
                super.updateItem(livre, empty);
                setText((empty || livre == null) ? null : livre.getTitre());
            }
        });

        // Converter pour que getValue() / setValue() fonctionnent correctement
        combo.setConverter(new StringConverter<>() {
            @Override
            public String toString(Livre livre) {
                return (livre == null) ? "" : livre.getTitre();
            }
            @Override
            public Livre fromString(String s) {
                // Retrouver le livre par titre dans la liste courante
                if (s == null || s.isEmpty()) return null;
                for (Livre l : combo.getItems()) {
                    if (l.getTitre().equalsIgnoreCase(s)) return l;
                }
                return null;
            }
        });
    }

    // ── Filtre en temps réel ──────────────────────────────────────────────────

    private static void appliquerFiltreRecherche(ComboBox<Livre> combo, LivreDAO livreDAO) {

        // Rendre le combo éditable pour capturer la frappe
        combo.setEditable(true);

        TextField editeur = combo.getEditor();

        // Liste complète sauvegardée pour réinitialiser si l'utilisateur efface tout
        ObservableList<Livre> listeTotale =
                FXCollections.observableArrayList(combo.getItems());

        editeur.textProperty().addListener((obs, ancien, saisi) -> {

            // Si la modification vient d'une sélection programmatique, on ignore
            if (combo.getValue() != null
                    && combo.getValue().getTitre().equals(saisi)) {
                return;
            }

            String terme = saisi == null ? "" : saisi.trim();

            if (terme.isEmpty()) {
                // Restaurer la liste complète
                combo.setItems(listeTotale);
                combo.show();
                return;
            }

            // Filtre côté client (pas d'aller-retour BDD à chaque touche)
            String termeLower = terme.toLowerCase();
            ObservableList<Livre> filtree = FXCollections.observableArrayList();
            for (Livre l : listeTotale) {
                if (l.getTitre().toLowerCase().contains(termeLower)
                        || (l.getAuteur() != null
                            && l.getAuteur().toLowerCase().contains(termeLower))) {
                    filtree.add(l);
                }
            }

            // Si aucun résultat côté client, on interroge la BDD (recherche étendue)
            if (filtree.isEmpty()) {
                try {
                    List<Livre> resultsBdd = livreDAO.rechercherParMotCle(terme);
                    filtree.setAll(resultsBdd);
                } catch (Exception e) {
                    System.err.println("Erreur recherche livre : " + e.getMessage());
                }
            }

            combo.setItems(filtree);
            combo.show();
        });

        // Quand l'utilisateur choisit un item dans la liste, on remet la liste totale
        // en arrière-plan pour que la prochaine ouverture soit complète
        combo.valueProperty().addListener((obs, ancien, nouveau) -> {
            if (nouveau != null) {
                combo.setItems(listeTotale);
            }
        });
    }
}
