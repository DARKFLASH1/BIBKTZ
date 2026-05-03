package bib.ktz.dao;

import bib.ktz.model.Utilisateur;
import bib.ktz.model.enums.Role;
import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;


public class UtilisateurDAO {

    private Connection connection;

    public UtilisateurDAO() {
        this.connection = DatabaseConnection.getInstance().getConnection();
    }

    
    public Utilisateur ajouter(Utilisateur utilisateur) throws SQLException {
        String sql = "INSERT INTO utilisateur (nom, prenom, date_naissance, sexe, email, "
                   + "identifiant, contact, motDePasse, role) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)";

        try (PreparedStatement ps = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, utilisateur.getNom());
            ps.setString(2, utilisateur.getPrenom());
            ps.setDate(3, Date.valueOf(utilisateur.getDateNaissance()));
            ps.setString(4, utilisateur.getSexe());
            ps.setString(5, utilisateur.getEmail());
            ps.setString(6, utilisateur.getIdentifiant());
            ps.setString(7, utilisateur.getContact());
            ps.setString(8, utilisateur.getMotDePasse());
            ps.setString(9, utilisateur.getRole().name()); // .name() convertit l'enum en String
            ps.executeUpdate();

            ResultSet keys = ps.getGeneratedKeys();
            if (keys.next()) utilisateur.setId(keys.getInt(1));
        }
        return utilisateur;
    }

    
    public Utilisateur trouverParIdentifiant(String identifiant) throws SQLException {
        String sql = "SELECT * FROM utilisateur WHERE identifiant=?";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, identifiant);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) return mapResultSetToUtilisateur(rs);
        }
        return null; // Retourne null si l'identifiant n'existe pas
    }

   
    public Utilisateur trouverParId(int id) throws SQLException {
        String sql = "SELECT * FROM utilisateur WHERE id=?";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setInt(1, id);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) return mapResultSetToUtilisateur(rs);
        }
        return null;
    }
    public Utilisateur trouverParEmail(String email) throws SQLException {
		String sql = "SELECT * FROM utilisateur WHERE email=?";
		try (PreparedStatement ps = connection.prepareStatement(sql)) {
			ps.setString(1, email);
			ResultSet rs = ps.executeQuery();
			if (rs.next()) return mapResultSetToUtilisateur(rs);
		}
		return null;
	}

    
    public List<Utilisateur> trouverTous() throws SQLException {
        List<Utilisateur> utilisateurs = new ArrayList<>();
        String sql = "SELECT * FROM utilisateur ORDER BY nom, prenom";
        try (Statement st = connection.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) {
                utilisateurs.add(mapResultSetToUtilisateur(rs));
            }
        }
        return utilisateurs;
    }

    
    public void modifier(Utilisateur utilisateur) throws SQLException {
        String sql = "UPDATE utilisateur SET nom=?, prenom=?, date_naissance=?, sexe=?, "
                   + "email=?, identifiant=?, contact=?, role=? WHERE id=?";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, utilisateur.getNom());
            ps.setString(2, utilisateur.getPrenom());
            ps.setDate(3, Date.valueOf(utilisateur.getDateNaissance()));
            ps.setString(4, utilisateur.getSexe());
            ps.setString(5, utilisateur.getEmail());
            ps.setString(6, utilisateur.getIdentifiant());
            ps.setString(7, utilisateur.getContact());
            ps.setString(8, utilisateur.getRole().name());
            ps.setInt(9, utilisateur.getId());
            ps.executeUpdate();
        }
    }

    
    public void modifierMotDePasse(int id, String motDePasseHashe) throws SQLException {
        String sql = "UPDATE utilisateur SET motDePasse=? WHERE id=?";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, motDePasseHashe);
            ps.setInt(2, id);
            ps.executeUpdate();
        }
    }

    
    public void supprimer(int id) throws SQLException {
        String sql = "DELETE FROM utilisateur WHERE id=?";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setInt(1, id);
            ps.executeUpdate();
        }
    }

    
    private Utilisateur mapResultSetToUtilisateur(ResultSet rs) throws SQLException {
        return new Utilisateur(
            rs.getInt("id"),
            rs.getString("nom"),
            rs.getString("prenom"),
            rs.getDate("date_naissance").toLocalDate(), // Conversion sql.Date → LocalDate
            rs.getString("sexe"),
            rs.getString("email"),
            rs.getString("identifiant"),
            rs.getString("contact"),
            rs.getString("motDePasse"),
            Role.valueOf(rs.getString("role")) // Conversion String → enum Role
        );
    }
}
