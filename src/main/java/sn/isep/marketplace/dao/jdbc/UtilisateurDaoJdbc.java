package sn.isep.marketplace.dao.jdbc;

import sn.isep.marketplace.dao.UtilisateurDao;
import sn.isep.marketplace.modele.Role;
import sn.isep.marketplace.modele.Utilisateur;
import sn.isep.marketplace.util.ConnectionPool;

import java.sql.*;
import java.util.Optional;

public class UtilisateurDaoJdbc implements UtilisateurDao {

    @Override
    public Utilisateur creer(Utilisateur u) {
        String sql = "INSERT INTO utilisateur (nom, email, mot_de_passe_hash, telephone, role, date_creation) VALUES (?, ?, ?, ?, ?, ?)";
        Connection conn = null;
        try {
            conn = ConnectionPool.getInstance().getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
                ps.setString(1, u.getNom());
                ps.setString(2, u.getEmail());
                ps.setString(3, u.getMotDePasseHash());
                ps.setString(4, u.getTelephone());
                ps.setString(5, u.getRole().name());
                ps.setTimestamp(6, Timestamp.valueOf(u.getDateCreation()));
                ps.executeUpdate();
                try (ResultSet rs = ps.getGeneratedKeys()) {
                    if (rs.next()) {
                        u.setId(rs.getLong(1));
                    }
                }
            }
            return u;
        } catch (SQLException e) {
            throw new IllegalStateException("Erreur creation utilisateur : " + e.getMessage(), e);
        } finally {
            ConnectionPool.getInstance().releaseConnection(conn);
        }
    }

    @Override
    public Optional<Utilisateur> trouverParId(Long id) {
        String sql = "SELECT id, nom, email, mot_de_passe_hash, telephone, role, date_creation FROM utilisateur WHERE id = ?";
        Connection conn = null;
        try {
            conn = ConnectionPool.getInstance().getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setLong(1, id);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        return Optional.of(mapper(rs));
                    }
                }
            }
            return Optional.empty();
        } catch (SQLException e) {
            throw new IllegalStateException("Erreur lecture utilisateur : " + e.getMessage(), e);
        } finally {
            ConnectionPool.getInstance().releaseConnection(conn);
        }
    }

    @Override
    public Optional<Utilisateur> trouverParEmail(String email) {
        String sql = "SELECT id, nom, email, mot_de_passe_hash, telephone, role, date_creation FROM utilisateur WHERE email = ?";
        Connection conn = null;
        try {
            conn = ConnectionPool.getInstance().getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, email);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        return Optional.of(mapper(rs));
                    }
                }
            }
            return Optional.empty();
        } catch (SQLException e) {
            throw new IllegalStateException("Erreur recherche utilisateur par email : " + e.getMessage(), e);
        } finally {
            ConnectionPool.getInstance().releaseConnection(conn);
        }
    }

    @Override
    public void mettreAJourRole(Long id, Role role) {
        String sql = "UPDATE utilisateur SET role = ? WHERE id = ?";
        Connection conn = null;
        try {
            conn = ConnectionPool.getInstance().getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, role.name());
                ps.setLong(2, id);
                ps.executeUpdate();
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Erreur mise a jour role : " + e.getMessage(), e);
        } finally {
            ConnectionPool.getInstance().releaseConnection(conn);
        }
    }

    private Utilisateur mapper(ResultSet rs) throws SQLException {
        Utilisateur u = new Utilisateur();
        u.setId(rs.getLong("id"));
        u.setNom(rs.getString("nom"));
        u.setEmail(rs.getString("email"));
        u.setMotDePasseHash(rs.getString("mot_de_passe_hash"));
        u.setTelephone(rs.getString("telephone"));
        u.setRole(Role.valueOf(rs.getString("role")));
        Timestamp ts = rs.getTimestamp("date_creation");
        if (ts != null) {
            u.setDateCreation(ts.toLocalDateTime());
        }
        return u;
    }
}
