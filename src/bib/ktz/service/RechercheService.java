package bib.ktz.service;

import bib.ktz.dao.DatabaseConnection;
import bib.ktz.dao.LivreDAO;
import bib.ktz.model.Livre;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;


public class RechercheService {

    private final Connection connection;
    private final LivreDAO   livreDAO;

    public RechercheService() {
        this.connection = DatabaseConnection.getInstance().getConnection();
        this.livreDAO   = new LivreDAO();
    }

    public static class FiltreRecherche {

        private String  motCle;
        private String  categorie;
        private String  langue;
        private Integer anneeMin;
        private Integer anneeMax;
        private boolean disponibleSeulement = false;

        public String  getMotCle()                    { return motCle; }
        public void    setMotCle(String motCle)        { this.motCle = motCle; }

        public String  getCategorie()                  { return categorie; }
        public void    setCategorie(String categorie)  { this.categorie = categorie; }

        public String  getLangue()                     { return langue; }
        public void    setLangue(String langue)         { this.langue = langue; }

        public Integer getAnneeMin()                   { return anneeMin; }
        public void    setAnneeMin(Integer anneeMin)   { this.anneeMin = anneeMin; }

        public Integer getAnneeMax()                   { return anneeMax; }
        public void    setAnneeMax(Integer anneeMax)   { this.anneeMax = anneeMax; }

        public boolean isDisponibleSeulement()          { return disponibleSeulement; }
        public void    setDisponibleSeulement(boolean d){ this.disponibleSeulement = d; }

        public boolean estVide() {
            return (motCle == null || motCle.isBlank())
                && (categorie == null || categorie.isBlank())
                && (langue    == null || langue.isBlank())
                && anneeMin == null
                && anneeMax == null
                && !disponibleSeulement;
        }
    }

    public List<Livre> rechercher(FiltreRecherche filtre) throws SQLException {

        if (filtre == null || filtre.estVide()) {
            return livreDAO.trouverTous();
        }

        StringBuilder sql = new StringBuilder("""
            SELECT DISTINCT l.*
            FROM livre l
            """);

        if (filtre.isDisponibleSeulement()) {
            sql.append("""
                JOIN exemplaire ex ON ex.livre_id = l.id
                    AND ex.etat = 'DISPONIBLE'
                """);
        }

        sql.append(" WHERE 1=1 ");

        List<Object> params = new ArrayList<>();

        // --- Filtre mot-clé (titre, auteur, ISBN, catégorie)
        if (filtre.getMotCle() != null && !filtre.getMotCle().isBlank()) {
            sql.append("""
                AND (
                    l.titre     LIKE ? OR
                    l.auteur    LIKE ? OR
                    l.isbn      LIKE ? OR
                    l.categorie LIKE ?
                )
                """);
            String pattern = "%" + filtre.getMotCle().trim() + "%";
            params.add(pattern);
            params.add(pattern);
            params.add(pattern);
            params.add(pattern);
        }

        // --- Filtre catégorie exacte
        if (filtre.getCategorie() != null && !filtre.getCategorie().isBlank()) {
            sql.append(" AND l.categorie = ? ");
            params.add(filtre.getCategorie().trim());
        }

        // --- Filtre langue exacte
        if (filtre.getLangue() != null && !filtre.getLangue().isBlank()) {
            sql.append(" AND l.langue = ? ");
            params.add(filtre.getLangue().trim());
        }

        // --- Filtre année min
        if (filtre.getAnneeMin() != null) {
            sql.append(" AND l.annee_Publication >= ? ");
            params.add(filtre.getAnneeMin());
        }

        // --- Filtre année max
        if (filtre.getAnneeMax() != null) {
            sql.append(" AND l.annee_Publication <= ? ");
            params.add(filtre.getAnneeMax());
        }

        sql.append(" ORDER BY l.titre ASC ");

        // --- Exécution
        List<Livre> resultats = new ArrayList<>();
        try (PreparedStatement ps = connection.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                Object val = params.get(i);
                if (val instanceof String)  ps.setString(i + 1, (String) val);
                else if (val instanceof Integer) ps.setInt(i + 1, (Integer) val);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    resultats.add(mapperLivre(rs));
                }
            }
        }
        return resultats;
    }

    public List<String> getCategories() throws SQLException {
        return getDistinct("SELECT DISTINCT categorie FROM livre WHERE categorie IS NOT NULL ORDER BY categorie");
    }

    /** Retourne toutes les langues distinctes présentes en base. */
    public List<String> getLangues() throws SQLException {
        return getDistinct("SELECT DISTINCT langue FROM livre WHERE langue IS NOT NULL ORDER BY langue");
    }

    /** Retourne la liste des années de publication disponibles. */
    public List<Integer> getAnnees() throws SQLException {
        List<Integer> annees = new ArrayList<>();
        String sql = "SELECT DISTINCT annee_Publication FROM livre WHERE annee_Publication IS NOT NULL ORDER BY annee_Publication DESC";
        try (Statement st = connection.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) annees.add(rs.getInt(1));
        }
        return annees;
    }

    // ----------------------------------------------------------------
    //  Helpers
    // ----------------------------------------------------------------

    private List<String> getDistinct(String sql) throws SQLException {
        List<String> liste = new ArrayList<>();
        try (Statement st = connection.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) liste.add(rs.getString(1));
        }
        return liste;
    }

    private Livre mapperLivre(ResultSet rs) throws SQLException {
        return new Livre(
            rs.getInt("id"),
            rs.getString("titre"),
            rs.getString("auteur"),
            rs.getString("edition"),
            rs.getString("isbn"),
            rs.getString("categorie"),
            rs.getString("langue"),
            rs.getInt("annee_Publication")
        );
    }
}
