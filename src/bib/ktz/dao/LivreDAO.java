package bib.ktz.dao;

import bib.ktz.model.Livre;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;


public class LivreDAO {

    private final Connection connection;

    public LivreDAO() {
        this.connection = DatabaseConnection.getInstance().getConnection();
    }

    public Livre ajouter(Livre livre) throws SQLException {
        String sql = "INSERT INTO livre (titre, auteur, edition, isbn, categorie, langue, annee_Publication) "
                   + "VALUES (?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, livre.getTitre());
            ps.setString(2, livre.getAuteur());
            ps.setString(3, livre.getEdition());
            ps.setString(4, livre.getIsbn());
            ps.setString(5, livre.getCategorie());
            ps.setString(6, livre.getLangue());
            ps.setInt(7, livre.getAnneePublication());
            ps.executeUpdate();
            ResultSet keys = ps.getGeneratedKeys();
            if (keys.next()) livre.setId(keys.getInt(1));
        }
        return livre;
    }

    public void modifier(Livre livre) throws SQLException {
        String sql = "UPDATE livre SET titre=?, auteur=?, edition=?, isbn=?, categorie=?, "
                   + "langue=?, annee_Publication=? WHERE id=?";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, livre.getTitre());
            ps.setString(2, livre.getAuteur());
            ps.setString(3, livre.getEdition());
            ps.setString(4, livre.getIsbn());
            ps.setString(5, livre.getCategorie());
            ps.setString(6, livre.getLangue());
            ps.setInt(7, livre.getAnneePublication());
            ps.setInt(8, livre.getId());
            ps.executeUpdate();
        }
    }

    public void supprimer(int id) throws SQLException {
        String sql = "DELETE FROM livre WHERE id=?";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setInt(1, id);
            ps.executeUpdate();
        }
    }


    public Livre trouverParId(int id) throws SQLException {
        String sql = "SELECT * FROM livre WHERE id=?";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setInt(1, id);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) return mapResultSetToLivre(rs);
        }
        return null;
    }

    public Livre trouverParIsbn(String isbn) throws SQLException {
        String sql = "SELECT * FROM livre WHERE isbn=?";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, isbn);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) return mapResultSetToLivre(rs);
        }
        return null;
    }

    public List<Livre> trouverTous() throws SQLException {
        List<Livre> livres = new ArrayList<>();
        String sql = "SELECT * FROM livre ORDER BY titre";
        try (Statement st = connection.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) livres.add(mapResultSetToLivre(rs));
        }
        return livres;
    }

    public List<Livre> rechercherParMotCle(String motCle) throws SQLException {
        List<Livre> livres = new ArrayList<>();
        String sql = "SELECT * FROM livre WHERE titre LIKE ? OR auteur LIKE ? OR isbn LIKE ? "
                   + "OR categorie LIKE ? ORDER BY titre";
        String pattern = "%" + motCle + "%";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, pattern);
            ps.setString(2, pattern);
            ps.setString(3, pattern);
            ps.setString(4, pattern);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) livres.add(mapResultSetToLivre(rs));
        }
        return livres;
    }

    public int compterExemplairesDisponibles(int livreId) throws SQLException {
        String sql = "SELECT COUNT(*) FROM exemplaire WHERE livre_id=? AND etat='DISPONIBLE'";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setInt(1, livreId);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) return rs.getInt(1);
        }
        return 0;
    }

    public List<Livre> trouverParCategorie(String categorie) throws SQLException {
        List<Livre> livres = new ArrayList<>();
        String sql = "SELECT * FROM livre WHERE categorie=? ORDER BY titre";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, categorie);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) livres.add(mapResultSetToLivre(rs));
        }
        return livres;
    }

    
    public List<LivrePopulaire> trouverLivresPopulaires(int limite) throws SQLException {
        List<LivrePopulaire> liste = new ArrayList<>();

        String sql = (limite > 0)
            ? "SELECT id, titre, auteur, categorie, nombre_emprunts, nombre_reservations "
              + "FROM vue_livres_populaires LIMIT ?"
            : "SELECT id, titre, auteur, categorie, nombre_emprunts, nombre_reservations "
              + "FROM vue_livres_populaires";

        if (limite > 0) {
            try (PreparedStatement ps = connection.prepareStatement(sql)) {
                ps.setInt(1, limite);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) liste.add(mapperVue(rs));
                }
            }
        } else {
            try (Statement st = connection.createStatement();
                 ResultSet rs = st.executeQuery(sql)) {
                while (rs.next()) liste.add(mapperVue(rs));
            }
        }
        return liste;
    }

    private LivrePopulaire mapperVue(ResultSet rs) throws SQLException {
        return new LivrePopulaire(
            rs.getInt("id"),
            rs.getString("titre"),
            rs.getString("auteur"),
            rs.getString("categorie"),
            rs.getLong("nombre_emprunts"),
            rs.getLong("nombre_reservations")
        );
    }

    public static class LivrePopulaire {
        private final int    id;
        private final String titre;
        private final String auteur;
        private final String categorie;
        private final long   nombreEmprunts;
        private final long   nombreReservations;

        public LivrePopulaire(int id, String titre, String auteur, String categorie,
                              long nombreEmprunts, long nombreReservations) {
            this.id                 = id;
            this.titre              = titre;
            this.auteur             = auteur;
            this.categorie          = categorie;
            this.nombreEmprunts     = nombreEmprunts;
            this.nombreReservations = nombreReservations;
        }

        public int    getId()                 { return id; }
        public String getTitre()              { return titre; }
        public String getAuteur()             { return auteur; }
        public String getCategorie()          { return categorie; }
        public long   getNombreEmprunts()     { return nombreEmprunts; }
        public long   getNombreReservations() { return nombreReservations; }
        public long   getScoreTotal()         { return nombreEmprunts + nombreReservations; }
    }


    private Livre mapResultSetToLivre(ResultSet rs) throws SQLException {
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
