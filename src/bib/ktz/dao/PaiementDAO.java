package bib.ktz.dao;

import bib.ktz.model.Paiement;
import bib.ktz.model.Abonnement;
import bib.ktz.model.Amende;

import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;


public class PaiementDAO {

    private final Connection connection;
    private final AbonnementDAO abonnementDAO;
    private final AmendeDAO amendeDAO;

    public PaiementDAO() {
        this.connection   = DatabaseConnection.getInstance().getConnection();
        this.abonnementDAO = new AbonnementDAO();
        this.amendeDAO    = new AmendeDAO();
    }


    public Paiement ajouter(Paiement paiement) throws SQLException {
        String sql = """
            INSERT INTO paiement
              (montant, datePaiement, abonnement_id, amende_id, methode_paiement, statut)
            VALUES (?, ?, ?, ?, ?, ?)
            """;

        try (PreparedStatement ps = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setBigDecimal(1, paiement.getMontant());
            ps.setDate(2, Date.valueOf(paiement.getDatePaiement()));

            // abonnement_id peut être NULL
            if (paiement.getAbonnement() != null) {
                ps.setInt(3, paiement.getAbonnement().getId());
            } else {
                ps.setNull(3, Types.INTEGER);
            }

            // amende_id peut être NULL
            if (paiement.getAmende() != null) {
                ps.setInt(4, paiement.getAmende().getId());
            } else {
                ps.setNull(4, Types.INTEGER);
            }

            ps.setString(5, paiement.getMethodePaiement());
            ps.setString(6, paiement.getStatut());
            ps.executeUpdate();

            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    paiement.setId(keys.getInt(1));
                }
            }
        }
        return paiement;
    }

    public List<Paiement> trouverTous() throws SQLException {
        String sql = "SELECT * FROM paiement ORDER BY datePaiement DESC";
        List<Paiement> liste = new ArrayList<>();
        try (Statement st = connection.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) {
                liste.add(mapperResultSet(rs));
            }
        }
        return liste;
    }

    /** Retourne un paiement par son id. */
    public Paiement trouverParId(int id) throws SQLException {
        String sql = "SELECT * FROM paiement WHERE id = ?";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return mapperResultSet(rs);
            }
        }
        return null;
    }

    /** Retourne tous les paiements liés à un abonnement. */
    public List<Paiement> trouverParAbonnement(int abonnementId) throws SQLException {
        String sql = "SELECT * FROM paiement WHERE abonnement_id = ? ORDER BY datePaiement DESC";
        List<Paiement> liste = new ArrayList<>();
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setInt(1, abonnementId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) liste.add(mapperResultSet(rs));
            }
        }
        return liste;
    }

    /** Retourne tous les paiements liés à une amende. */
    public List<Paiement> trouverParAmende(int amendeId) throws SQLException {
        String sql = "SELECT * FROM paiement WHERE amende_id = ? ORDER BY datePaiement DESC";
        List<Paiement> liste = new ArrayList<>();
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setInt(1, amendeId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) liste.add(mapperResultSet(rs));
            }
        }
        return liste;
    }

    /** Retourne tous les paiements d'un utilisateur (via ses abonnements). */
    public List<Paiement> trouverParUtilisateur(int utilisateurId) throws SQLException {
        String sql = """
            SELECT p.*
            FROM paiement p
            LEFT JOIN abonnement a ON a.id = p.abonnement_id
            LEFT JOIN amende am   ON am.id = p.amende_id
            LEFT JOIN emprunt e   ON e.id  = am.emprunt_id
            WHERE a.utilisateur_id = ? OR e.utilisateur_id = ?
            ORDER BY p.datePaiement DESC
            """;
        List<Paiement> liste = new ArrayList<>();
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setInt(1, utilisateurId);
            ps.setInt(2, utilisateurId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) liste.add(mapperResultSet(rs));
            }
        }
        return liste;
    }

    public void modifierStatut(int paiementId, String statut) throws SQLException {
        String sql = "UPDATE paiement SET statut = ? WHERE id = ?";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, statut);
            ps.setInt(2, paiementId);
            ps.executeUpdate();
        }
    }

    public double totalEncaisse(LocalDate debut, LocalDate fin) throws SQLException {
        String sql = """
            SELECT COALESCE(SUM(montant), 0)
            FROM paiement
            WHERE statut = 'EFFECTUE'
              AND datePaiement BETWEEN ? AND ?
            """;
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setDate(1, Date.valueOf(debut));
            ps.setDate(2, Date.valueOf(fin));
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getDouble(1);
            }
        }
        return 0.0;
    }

    // ----------------------------------------------------------------
    //  MAPPING
    // ----------------------------------------------------------------

    private Paiement mapperResultSet(ResultSet rs) throws SQLException {
        Paiement p = new Paiement();
        p.setId(rs.getInt("id"));
        p.setMontant(rs.getBigDecimal("montant"));
        p.setDatePaiement(rs.getDate("datePaiement").toLocalDate());
        p.setMethodePaiement(rs.getString("methode_paiement"));
        p.setStatut(rs.getString("statut"));

        int abonnementId = rs.getInt("abonnement_id");
        if (!rs.wasNull()) {
            Abonnement a = abonnementDAO.trouverParId(abonnementId);
            p.setAbonnement(a);
        }

        int amendeId = rs.getInt("amende_id");
        if (!rs.wasNull()) {
            Amende am = amendeDAO.trouverParId(amendeId);
            p.setAmende(am);
        }

        return p;
    }
}
