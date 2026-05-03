package bib.ktz.dao;

import bib.ktz.model.Notification;
import bib.ktz.model.enums.StatutNotification;

import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class NotificationDAO {

    private final Connection connection;
    private final UtilisateurDAO utilisateurDAO;

    public NotificationDAO() {
        this.connection      = DatabaseConnection.getInstance().getConnection();
        this.utilisateurDAO  = new UtilisateurDAO();
    }


    public Notification ajouter(Notification notification) throws SQLException {
        String sql = "INSERT INTO notification (type, contenu, date, statut, utilisateur_id) VALUES (?, ?, ?, ?, ?)";
        try (PreparedStatement ps = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, notification.getType());
            ps.setString(2, notification.getContenu());
            ps.setDate(3, Date.valueOf(notification.getDate()));
            ps.setString(4, notification.getStatut().name());
            ps.setInt(5, notification.getUtilisateur().getId());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) notification.setId(keys.getInt(1));
            }
        }
        return notification;
    }
    public List<Notification> trouverNonLuesParUtilisateur(int utilisateurId) throws SQLException {
        String sql = "SELECT * FROM notification WHERE utilisateur_id = ? AND statut = 'NON_LU' ORDER BY date DESC";
        return requeteAvecParam(sql, utilisateurId);
    }

    public List<Notification> trouverParUtilisateur(int utilisateurId) throws SQLException {
        String sql = "SELECT * FROM notification WHERE utilisateur_id = ? ORDER BY date DESC";
        return requeteAvecParam(sql, utilisateurId);
    }

    public int compterNonLues(int utilisateurId) throws SQLException {
        String sql = "SELECT COUNT(*) FROM notification WHERE utilisateur_id = ? AND statut = 'NON_LU'";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setInt(1, utilisateurId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getInt(1);
            }
        }
        return 0;
    }

    public void marquerCommeLue(int notificationId) throws SQLException {
        String sql = "UPDATE notification SET statut = 'LU' WHERE id = ?";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setInt(1, notificationId);
            ps.executeUpdate();
        }
    }

    public void marquerToutesCommeLues(int utilisateurId) throws SQLException {
        String sql = "UPDATE notification SET statut = 'LU' WHERE utilisateur_id = ?";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setInt(1, utilisateurId);
            ps.executeUpdate();
        }
    }

    public boolean existeDuJour(int utilisateurId, String type, LocalDate date) throws SQLException {
        String sql = "SELECT COUNT(*) FROM notification WHERE utilisateur_id = ? AND type = ? AND date = ?";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setInt(1, utilisateurId);
            ps.setString(2, type);
            ps.setDate(3, Date.valueOf(date));
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getInt(1) > 0;
            }
        }
        return false;
    }


    private List<Notification> requeteAvecParam(String sql, int param) throws SQLException {
        List<Notification> liste = new ArrayList<>();
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setInt(1, param);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) liste.add(mapperResultSet(rs));
            }
        }
        return liste;
    }

    private Notification mapperResultSet(ResultSet rs) throws SQLException {
        Notification n = new Notification();
        n.setId(rs.getInt("id"));
        n.setType(rs.getString("type"));
        n.setContenu(rs.getString("contenu"));
        n.setDate(rs.getDate("date").toLocalDate());
        n.setStatut(StatutNotification.valueOf(rs.getString("statut")));
        n.setUtilisateur(utilisateurDAO.trouverParId(rs.getInt("utilisateur_id")));
        return n;
    }
}
