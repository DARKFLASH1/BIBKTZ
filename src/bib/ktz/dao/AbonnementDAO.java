package bib.ktz.dao;

import bib.ktz.model.Abonnement;
import bib.ktz.model.enums.StatutAbonnement;
import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;


public class AbonnementDAO {

    private Connection connection;
    private UtilisateurDAO utilisateurDAO;

    public AbonnementDAO() {
        this.connection      = DatabaseConnection.getInstance().getConnection();
        this.utilisateurDAO  = new UtilisateurDAO();
    }

    public Abonnement ajouter(Abonnement abonnement) throws SQLException {
        String sql = "INSERT INTO abonnement (type, dateDebut, dateFin, statutPaiement, utilisateur_id, montant) "
                   + "VALUES (?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, abonnement.getType());
            ps.setDate(2, Date.valueOf(abonnement.getDateDebut()));
            ps.setDate(3, Date.valueOf(abonnement.getDateFin()));
            ps.setString(4, abonnement.getStatutPaiement().name());
            ps.setInt(5, abonnement.getUtilisateur().getId());
            ps.setDouble(6, abonnement.getMontant());
            ps.executeUpdate();
            ResultSet keys = ps.getGeneratedKeys();
            if (keys.next()) abonnement.setId(keys.getInt(1));
        }
        return abonnement;
    }
 
    public Abonnement trouverParId(int id) throws SQLException {
        String sql = "SELECT * FROM abonnement WHERE id=?";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return mapperResultSet(rs);
            }
        }
        return null;
    }

    public List<Abonnement> trouverTous() throws SQLException {
        List<Abonnement> liste = new ArrayList<>();
        String sql = "SELECT * FROM abonnement ORDER BY dateDebut DESC";
        try (Statement st = connection.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) liste.add(mapperResultSet(rs));
        }
        return liste;
    }

    public void modifierStatut(int id, StatutAbonnement statut) throws SQLException {
        String sql = "UPDATE abonnement SET statutPaiement=? WHERE id=?";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, statut.name());
            ps.setInt(2, id);
            ps.executeUpdate();
        }
    }

    /**
     * Retourne le dernier abonnement de l'utilisateur, qu'il soit actif ou expiré.
     * Utile pour afficher la date d'expiration au lecteur sans abonnement actif.
     */
    public Abonnement trouverDernierAbonnement(int utilisateurId) throws SQLException {
        String sql = "SELECT * FROM abonnement WHERE utilisateur_id=? ORDER BY dateFin DESC LIMIT 1";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setInt(1, utilisateurId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return mapperResultSet(rs);
            }
        }
        return null;
    }

    public Abonnement trouverAbonnementActif(int utilisateurId) throws SQLException {
        String sql = "SELECT * FROM abonnement WHERE utilisateur_id=? AND statutPaiement='PAYE' "
                   + "AND dateFin >= CURDATE() ORDER BY dateFin DESC LIMIT 1";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setInt(1, utilisateurId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return mapperResultSet(rs);
            }
        }
        return null;
    }

    public List<Abonnement> trouverExpirantAvant(LocalDate date) throws SQLException {
        List<Abonnement> liste = new ArrayList<>();
        String sql = "SELECT * FROM abonnement WHERE statutPaiement='PAYE' "
                   + "AND dateFin BETWEEN CURDATE() AND ?";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setDate(1, Date.valueOf(date));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) liste.add(mapperResultSet(rs));
            }
        }
        return liste;
    }

    private Abonnement mapperResultSet(ResultSet rs) throws SQLException {
        Abonnement ab = new Abonnement();
        ab.setId(rs.getInt("id"));
        ab.setType(rs.getString("type"));
        ab.setDateDebut(rs.getDate("dateDebut").toLocalDate());
        ab.setDateFin(rs.getDate("dateFin").toLocalDate());
        ab.setStatutPaiement(StatutAbonnement.valueOf(rs.getString("statutPaiement")));
        ab.setMontant(rs.getDouble("montant"));
        ab.setUtilisateur(utilisateurDAO.trouverParId(rs.getInt("utilisateur_id")));
        return ab;
    }
}
