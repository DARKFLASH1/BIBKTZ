package bib.ktz.dao;

import bib.ktz.model.Reservation;
import bib.ktz.model.enums.StatutReservation;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;


public class ReservationDAO {

    private Connection connection;
    private UtilisateurDAO utilisateurDAO;
    private LivreDAO livreDAO;

    public ReservationDAO() {
        this.connection      = DatabaseConnection.getInstance().getConnection();
        this.utilisateurDAO  = new UtilisateurDAO();
        this.livreDAO        = new LivreDAO();
    }

    public Reservation ajouter(Reservation reservation) throws SQLException {
        String sql = "INSERT INTO reservation (dateReservation, statut, utilisateur_id, livre_id) VALUES (?, ?, ?, ?)";
        try (PreparedStatement ps = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setDate(1, Date.valueOf(reservation.getDateReservation()));
            ps.setString(2, reservation.getStatut().name());
            ps.setInt(3, reservation.getUtilisateur().getId());
            ps.setInt(4, reservation.getLivre().getId());
            ps.executeUpdate();
            ResultSet keys = ps.getGeneratedKeys();
            if (keys.next()) reservation.setId(keys.getInt(1));
        }
        return reservation;
    }

    public List<Reservation> trouverTous() throws SQLException {
        String sql = "SELECT * FROM reservation ORDER BY dateReservation DESC";
        return requeteResultList(sql);
    }

    public List<Reservation> trouverParUtilisateur(int utilisateurId) throws SQLException {
        List<Reservation> liste = new ArrayList<>();
        String sql = "SELECT * FROM reservation WHERE utilisateur_id=? ORDER BY dateReservation DESC";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setInt(1, utilisateurId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) liste.add(mapperResultSet(rs));
            }
        }
        return liste;
    }

    
    public List<Reservation> trouverParStatut(String statut) throws SQLException {
        List<Reservation> liste = new ArrayList<>();
        String sql = "SELECT * FROM reservation WHERE statut=? ORDER BY dateReservation DESC";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, statut);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) liste.add(mapperResultSet(rs));
            }
        }
        return liste;
    }

    public void modifierStatut(int id, StatutReservation statut) throws SQLException {
        String sql = "UPDATE reservation SET statut=? WHERE id=?";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, statut.name());
            ps.setInt(2, id);
            ps.executeUpdate();
        }
    }

    public Reservation trouverPremiereEnAttenteParLivre(int livreId) throws SQLException {
        String sql = "SELECT * FROM reservation WHERE livre_id=? AND statut='EN_ATTENTE' ORDER BY dateReservation ASC LIMIT 1";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setInt(1, livreId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return mapperResultSet(rs);
            }
        }
        return null;
    }

    public List<Reservation> trouverActivesParLivre(int livreId) throws SQLException {
        List<Reservation> liste = new ArrayList<>();
        String sql = "SELECT * FROM reservation WHERE livre_id=? AND (statut='EN_ATTENTE' OR statut='CONFIRMEE')";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setInt(1, livreId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) liste.add(mapperResultSet(rs));
            }
        }
        return liste;
    }

    private List<Reservation> requeteResultList(String sql) throws SQLException {
        List<Reservation> liste = new ArrayList<>();
        try (Statement st = connection.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) liste.add(mapperResultSet(rs));
        }
        return liste;
    }

    private Reservation mapperResultSet(ResultSet rs) throws SQLException {
        Reservation r = new Reservation();
        r.setId(rs.getInt("id"));
        r.setDateReservation(rs.getDate("dateReservation").toLocalDate());
        r.setStatut(StatutReservation.valueOf(rs.getString("statut")));
        r.setUtilisateur(utilisateurDAO.trouverParId(rs.getInt("utilisateur_id")));
        r.setLivre(livreDAO.trouverParId(rs.getInt("livre_id")));
        return r;
    }
}
