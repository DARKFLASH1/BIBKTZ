package bib.ktz.dao;

import bib.ktz.model.Emprunt;
import bib.ktz.model.enums.StatutEmprunt;
import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;


public class EmpruntDAO {

    private Connection connection;
    private UtilisateurDAO utilisateurDAO;
    private ExemplaireDAO exemplaireDAO;

    public EmpruntDAO() {
        this.connection      = DatabaseConnection.getInstance().getConnection();
        this.utilisateurDAO  = new UtilisateurDAO();
        this.exemplaireDAO   = new ExemplaireDAO();
    }

    public Emprunt trouverParId(int id) throws SQLException {
        String sql = "SELECT * FROM emprunt WHERE id=?";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setInt(1, id);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) return mapResultSetToEmprunt(rs);
        }
        return null;
    }

    public Emprunt ajouter(Emprunt emprunt) throws SQLException {
        String sql = "INSERT INTO emprunt (dateDebut, dateRetourPrevue, dateRetourReelle, statut, "
                   + "utilisateur_id, exemplaire_id) VALUES (?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setDate(1, Date.valueOf(emprunt.getDateDebut()));
            ps.setDate(2, Date.valueOf(emprunt.getDateRetourPrevue()));
            if (emprunt.getDateRetourReelle() != null) {
                ps.setDate(3, Date.valueOf(emprunt.getDateRetourReelle()));
            } else {
                ps.setNull(3, Types.DATE);
            }
            ps.setString(4, emprunt.getStatut().name());
            ps.setInt(5, emprunt.getUtilisateur().getId());
            ps.setInt(6, emprunt.getExemplaire().getId());
            ps.executeUpdate();
            ResultSet keys = ps.getGeneratedKeys();
            if (keys.next()) emprunt.setId(keys.getInt(1));
        }
        return emprunt;
    }

    public void retournerLivre(int empruntId, LocalDate dateRetour, StatutEmprunt statut)
            throws SQLException {
        String sql = "UPDATE emprunt SET dateRetourReelle=?, statut=? WHERE id=?";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setDate(1, Date.valueOf(dateRetour));
            ps.setString(2, statut.name());
            ps.setInt(3, empruntId);
            ps.executeUpdate();
        }
    }

    public void modifierStatut(int empruntId, String statut) throws SQLException {
        String sql = "UPDATE emprunt SET statut=? WHERE id=?";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, statut);
            ps.setInt(2, empruntId);
            ps.executeUpdate();
        }
    }

    public List<Emprunt> trouverEmpruntsEnCours(int utilisateurId) throws SQLException {
        List<Emprunt> emprunts = new ArrayList<>();
        String sql = "SELECT * FROM emprunt WHERE utilisateur_id=? AND statut='EN_COURS'";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setInt(1, utilisateurId);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) emprunts.add(mapResultSetToEmprunt(rs));
        }
        return emprunts;
    }

    public List<Emprunt> trouverEnCours() throws SQLException {
        List<Emprunt> emprunts = new ArrayList<>();
        String sql = "SELECT * FROM emprunt WHERE statut='EN_COURS'";
        try (Statement st = connection.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) emprunts.add(mapResultSetToEmprunt(rs));
        }
        return emprunts;
    }

    public List<Emprunt> trouverEnCoursOuRetardParUtilisateur(int utilisateurId) throws SQLException {
        List<Emprunt> emprunts = new ArrayList<>();
        String sql = "SELECT * FROM emprunt WHERE utilisateur_id=? AND statut IN ('EN_COURS','EN_RETARD')";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setInt(1, utilisateurId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) emprunts.add(mapResultSetToEmprunt(rs));
            }
        }
        return emprunts;
    }

    public List<Emprunt> trouverEnCoursParUtilisateur(int utilisateurId) throws SQLException {
        List<Emprunt> emprunts = new ArrayList<>();
        String sql = "SELECT * FROM emprunt WHERE statut='EN_COURS' AND utilisateur_id=?";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setInt(1, utilisateurId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) emprunts.add(mapResultSetToEmprunt(rs));
            }
        }
        return emprunts;
    }

    public List<Emprunt> trouverEmpruntsEnRetard() throws SQLException {
        return trouverEnRetard();
    }

    public List<Emprunt> trouverEnRetard() throws SQLException {
        List<Emprunt> emprunts = new ArrayList<>();
        String sql = "SELECT * FROM emprunt WHERE statut='EN_RETARD'";
        try (Statement st = connection.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) emprunts.add(mapResultSetToEmprunt(rs));
        }
        return emprunts;
    }

    public List<Emprunt> trouverEnRetardParUtilisateur(int utilisateurId) throws SQLException {
        List<Emprunt> emprunts = new ArrayList<>();
        String sql = "SELECT * FROM emprunt WHERE statut='EN_RETARD' AND utilisateur_id=?";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setInt(1, utilisateurId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) emprunts.add(mapResultSetToEmprunt(rs));
            }
        }
        return emprunts;
    }

    public List<Emprunt> trouverParDateRetourPrevue(LocalDate date) throws SQLException {
        List<Emprunt> emprunts = new ArrayList<>();
        String sql = "SELECT * FROM emprunt WHERE dateRetourPrevue=? AND statut='EN_COURS'";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setDate(1, Date.valueOf(date));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) emprunts.add(mapResultSetToEmprunt(rs));
            }
        }
        return emprunts;
    }

    public List<Emprunt> trouverTous() throws SQLException {
        List<Emprunt> emprunts = new ArrayList<>();
        String sql = "SELECT * FROM emprunt ORDER BY dateDebut DESC";
        try (Statement st = connection.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) emprunts.add(mapResultSetToEmprunt(rs));
        }
        return emprunts;
    }

    private Emprunt mapResultSetToEmprunt(ResultSet rs) throws SQLException {
        Emprunt emprunt = new Emprunt();
        emprunt.setId(rs.getInt("id"));
        emprunt.setDateDebut(rs.getDate("dateDebut").toLocalDate());
        emprunt.setDateRetourPrevue(rs.getDate("dateRetourPrevue").toLocalDate());
        Date dateReelle = rs.getDate("dateRetourReelle");
        if (dateReelle != null) emprunt.setDateRetourReelle(dateReelle.toLocalDate());
        emprunt.setStatut(StatutEmprunt.valueOf(rs.getString("statut")));
        emprunt.setUtilisateur(utilisateurDAO.trouverParId(rs.getInt("utilisateur_id")));
        emprunt.setExemplaire(exemplaireDAO.trouverParId(rs.getInt("exemplaire_id")));
        return emprunt;
    }
}
