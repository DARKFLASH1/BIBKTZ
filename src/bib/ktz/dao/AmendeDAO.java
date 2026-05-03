package bib.ktz.dao;

import bib.ktz.model.Amende;
import bib.ktz.model.enums.StatutAmende;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;


public class AmendeDAO {

    private final Connection connection;

    public AmendeDAO() {
        this.connection = DatabaseConnection.getInstance().getConnection();
    }

    // ----------------------------------------------------------------
    //  ÉCRITURE
    // ----------------------------------------------------------------

    public Amende ajouter(Amende amende) throws SQLException {
        String sql = "INSERT INTO amende (montant, raison, date, statut, emprunt_id) VALUES (?, ?, ?, ?, ?)";
        try (PreparedStatement ps = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setDouble(1, amende.getMontant());
            ps.setString(2, amende.getRaison());
            ps.setDate(3, Date.valueOf(amende.getDate()));
            ps.setString(4, amende.getStatut().name());
            ps.setInt(5, amende.getEmprunt().getId());
            ps.executeUpdate();
            ResultSet keys = ps.getGeneratedKeys();
            if (keys.next()) amende.setId(keys.getInt(1));
        }
        return amende;
    }

    public void marquerPayee(int amendeId) throws SQLException {
        String sql = "UPDATE amende SET statut=? WHERE id=?";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, StatutAmende.PAYEE.name());
            ps.setInt(2, amendeId);
            ps.executeUpdate();
        }
    }

    // ----------------------------------------------------------------
    //  LECTURE
    // ----------------------------------------------------------------

    /** Récupère une amende par son identifiant. Retourne null si non trouvée. */
    public Amende trouverParId(int id) throws SQLException {
        String sql = "SELECT * FROM amende WHERE id=?";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return mapperResultSet(rs);
            }
        }
        return null;
    }

   
    public List<Amende> trouverTous() throws SQLException {
        List<Amende> amendes = new ArrayList<>();
        String sql = "SELECT * FROM amende ORDER BY date DESC";
        try (Statement st = connection.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) amendes.add(mapperResultSet(rs));
        }
        return amendes;
    }

   
    public List<Amende> trouverImpayees() throws SQLException {
        List<Amende> amendes = new ArrayList<>();
        String sql = "SELECT * FROM amende WHERE statut='EN_ATTENTE' ORDER BY date DESC";
        try (Statement st = connection.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) amendes.add(mapperResultSet(rs));
        }
        return amendes;
    }

    /** Amendes EN_ATTENTE pour un utilisateur précis (existant, conservé). */
    public List<Amende> trouverAmendesEnAttente(int utilisateurId) throws SQLException {
        List<Amende> amendes = new ArrayList<>();
        String sql = "SELECT a.* FROM amende a JOIN emprunt e ON a.emprunt_id = e.id "
                   + "WHERE e.utilisateur_id=? AND a.statut='EN_ATTENTE'";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setInt(1, utilisateurId);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) amendes.add(mapperResultSet(rs));
        }
        return amendes;
    }

    // ----------------------------------------------------------------
    //  MAPPING
    // ----------------------------------------------------------------

    private Amende mapperResultSet(ResultSet rs) throws SQLException {
        Amende a = new Amende();
        a.setId(rs.getInt("id"));
        a.setMontant(rs.getDouble("montant"));
        a.setRaison(rs.getString("raison"));
        a.setDate(rs.getDate("date").toLocalDate());
        a.setStatut(StatutAmende.valueOf(rs.getString("statut")));
        // Stub emprunt avec l'id pour éviter NPE sur amende.getEmprunt().getId()
        bib.ktz.model.Emprunt empruntStub = new bib.ktz.model.Emprunt();
        empruntStub.setId(rs.getInt("emprunt_id"));
        a.setEmprunt(empruntStub);
        return a;
    }
}
