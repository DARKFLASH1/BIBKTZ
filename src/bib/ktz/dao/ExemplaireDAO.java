package bib.ktz.dao;

import bib.ktz.model.Exemplaire;
import bib.ktz.model.enums.EtatExemplaire;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;


public class ExemplaireDAO {

    private Connection connection;
    private LivreDAO livreDAO;

    public ExemplaireDAO() {
        this.connection = DatabaseConnection.getInstance().getConnection();
        this.livreDAO = new LivreDAO();
    }

    
    public Exemplaire ajouter(Exemplaire exemplaire) throws SQLException {
        String sql = "INSERT INTO exemplaire (numero, etat, livre_id) VALUES (?, ?, ?)";
        try (PreparedStatement ps = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, exemplaire.getNumero());
            ps.setString(2, exemplaire.getEtat().name());
            ps.setInt(3, exemplaire.getLivre().getId());
            ps.executeUpdate();
            ResultSet keys = ps.getGeneratedKeys();
            if (keys.next()) exemplaire.setId(keys.getInt(1));
        }
        return exemplaire;
    }

    
    public void modifierEtat(int exemplaireId, EtatExemplaire nouvelEtat) throws SQLException {
        String sql = "UPDATE exemplaire SET etat=? WHERE id=?";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, nouvelEtat.name());
            ps.setInt(2, exemplaireId);
            ps.executeUpdate();
        }
    }

    
    public Exemplaire trouverParId(int id) throws SQLException {
        String sql = "SELECT * FROM exemplaire WHERE id=?";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setInt(1, id);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) return mapResultSetToExemplaire(rs);
        }
        return null;
    }

    
    public Exemplaire trouverExemplaireDisponible(int livreId) throws SQLException {
        String sql = "SELECT * FROM exemplaire WHERE livre_id=? AND etat='DISPONIBLE' LIMIT 1";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setInt(1, livreId);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) return mapResultSetToExemplaire(rs);
        }
        return null; // Aucun exemplaire disponible
    }

    
    public List<Exemplaire> trouverParLivre(int livreId) throws SQLException {
        List<Exemplaire> exemplaires = new ArrayList<>();
        String sql = "SELECT * FROM exemplaire WHERE livre_id=?";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setInt(1, livreId);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) exemplaires.add(mapResultSetToExemplaire(rs));
        }
        return exemplaires;
    }

    private Exemplaire mapResultSetToExemplaire(ResultSet rs) throws SQLException {
        return new Exemplaire(
            rs.getInt("id"),
            rs.getString("numero"),
            EtatExemplaire.valueOf(rs.getString("etat")),
            livreDAO.trouverParId(rs.getInt("livre_id"))
        );
    }
}
