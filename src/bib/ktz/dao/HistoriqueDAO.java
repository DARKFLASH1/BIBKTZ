package bib.ktz.dao;

import bib.ktz.model.Historique;

import java.sql.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;


public class HistoriqueDAO {

    private final Connection connection;
    private final UtilisateurDAO utilisateurDAO;

    public HistoriqueDAO() {
        this.connection    = DatabaseConnection.getInstance().getConnection();
        this.utilisateurDAO = new UtilisateurDAO();
    }

    // ----------------------------------------------------------------
    //  CREATE
    // ----------------------------------------------------------------

    public Historique ajouter(Historique h) throws SQLException {
        String sql = """
            INSERT INTO historique
              (dateMouvement, type, description, utilisateur_id, emprunt_id, reservation_id, livre_id)
            VALUES (?, ?, ?, ?, ?, ?, ?)
            """;
        try (PreparedStatement ps = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setTimestamp(1, Timestamp.valueOf(h.getDateMouvement()));
            ps.setString(2, h.getType());
            ps.setString(3, h.getDescription());
            ps.setInt(4, h.getUtilisateur().getId());

            setNullableInt(ps, 5, h.getEmpruntId());
            setNullableInt(ps, 6, h.getReservationId());
            setNullableInt(ps, 7, h.getLivreId());

            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) h.setId(keys.getInt(1));
            }
        }
        return h;
    }


    public void enregistrerEmprunt(int utilisateurId, int empruntId, int livreId, String description)
            throws SQLException {
        ajouter(buildHistorique("EMPRUNT", utilisateurId, empruntId, null, livreId, description));
    }

    public void enregistrerRetour(int utilisateurId, int empruntId, int livreId, String description)
            throws SQLException {
        ajouter(buildHistorique("RETOUR", utilisateurId, empruntId, null, livreId, description));
    }

    public void enregistrerReservation(int utilisateurId, int reservationId, int livreId, String description)
            throws SQLException {
        ajouter(buildHistorique("RESERVATION", utilisateurId, null, reservationId, livreId, description));
    }

    public void enregistrerAnnulation(int utilisateurId, int reservationId, int livreId, String description)
            throws SQLException {
        ajouter(buildHistorique("ANNULATION", utilisateurId, null, reservationId, livreId, description));
    }

    public void enregistrerPaiement(int utilisateurId, String description) throws SQLException {
        ajouter(buildHistorique("PAIEMENT", utilisateurId, null, null, null, description));
    }

    public void enregistrerConnexion(int utilisateurId) throws SQLException {
        ajouter(buildHistorique("CONNEXION", utilisateurId, null, null, null, "Connexion au système"));
    }

    public List<Historique> trouverTous() throws SQLException {
        return requeteHistorique("SELECT * FROM historique ORDER BY dateMouvement DESC");
    }

    /** Mouvements d'un utilisateur. */
    public List<Historique> trouverParUtilisateur(int utilisateurId) throws SQLException {
        String sql = "SELECT * FROM historique WHERE utilisateur_id = ? ORDER BY dateMouvement DESC";
        return requeteHistoriqueAvecParam(sql, utilisateurId);
    }

    /** Mouvements liés à un livre. */
    public List<Historique> trouverParLivre(int livreId) throws SQLException {
        String sql = "SELECT * FROM historique WHERE livre_id = ? ORDER BY dateMouvement DESC";
        return requeteHistoriqueAvecParam(sql, livreId);
    }

    /** Mouvements d'un type donné (ex: "EMPRUNT"). */
    public List<Historique> trouverParType(String type) throws SQLException {
        String sql = "SELECT * FROM historique WHERE type = ? ORDER BY dateMouvement DESC";
        List<Historique> liste = new ArrayList<>();
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, type);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) liste.add(mapperResultSet(rs));
            }
        }
        return liste;
    }

    /** Mouvements sur une période. */
    public List<Historique> trouverParPeriode(LocalDateTime debut, LocalDateTime fin) throws SQLException {
        String sql = """
            SELECT * FROM historique
            WHERE dateMouvement BETWEEN ? AND ?
            ORDER BY dateMouvement DESC
            """;
        List<Historique> liste = new ArrayList<>();
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setTimestamp(1, Timestamp.valueOf(debut));
            ps.setTimestamp(2, Timestamp.valueOf(fin));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) liste.add(mapperResultSet(rs));
            }
        }
        return liste;
    }


    private Historique buildHistorique(String type, int utilisateurId,
                                       Integer empruntId, Integer reservationId,
                                       Integer livreId, String description) {
        Historique h = new Historique();
        h.setDateMouvement(LocalDateTime.now());
        h.setType(type);
        h.setDescription(description);
        try {
			h.setUtilisateur(utilisateurDAO.trouverParId(utilisateurId));
		} catch (SQLException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}
        h.setEmpruntId(empruntId);
        h.setReservationId(reservationId);
        h.setLivreId(livreId);
        return h;
    }

    private List<Historique> requeteHistorique(String sql) throws SQLException {
        List<Historique> liste = new ArrayList<>();
        try (Statement st = connection.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) liste.add(mapperResultSet(rs));
        }
        return liste;
    }

    private List<Historique> requeteHistoriqueAvecParam(String sql, int param) throws SQLException {
        List<Historique> liste = new ArrayList<>();
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setInt(1, param);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) liste.add(mapperResultSet(rs));
            }
        }
        return liste;
    }

    private Historique mapperResultSet(ResultSet rs) throws SQLException {
        Historique h = new Historique();
        h.setId(rs.getInt("id"));
        h.setDateMouvement(rs.getTimestamp("dateMouvement").toLocalDateTime());
        h.setType(rs.getString("type"));
        h.setDescription(rs.getString("description"));
        h.setUtilisateur(utilisateurDAO.trouverParId(rs.getInt("utilisateur_id")));

        int empruntId = rs.getInt("emprunt_id");
        h.setEmpruntId(rs.wasNull() ? null : empruntId);

        int reservationId = rs.getInt("reservation_id");
        h.setReservationId(rs.wasNull() ? null : reservationId);

        int livreId = rs.getInt("livre_id");
        h.setLivreId(rs.wasNull() ? null : livreId);

        return h;
    }

    private void setNullableInt(PreparedStatement ps, int index, Integer value) throws SQLException {
        if (value != null) ps.setInt(index, value);
        else               ps.setNull(index, Types.INTEGER);
    }
}
