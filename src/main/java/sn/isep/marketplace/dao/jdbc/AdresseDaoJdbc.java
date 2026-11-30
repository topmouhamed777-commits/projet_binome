package sn.isep.marketplace.dao.jdbc;

import sn.isep.marketplace.dao.AdresseDao;
import sn.isep.marketplace.modele.Adresse;
import sn.isep.marketplace.util.ConnectionPool;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class AdresseDaoJdbc implements AdresseDao {

    @Override
    public Adresse creer(Adresse a) {
        String sql = "INSERT INTO adresse (utilisateur_id, libelle, rue, ville, telephone, est_defaut) VALUES (?, ?, ?, ?, ?, ?)";
        Connection conn = null;
        try {
            conn = ConnectionPool.getInstance().getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
                ps.setLong(1, a.getUtilisateurId());
                ps.setString(2, a.getLibelle());
                ps.setString(3, a.getRue());
                ps.setString(4, a.getVille());
                ps.setString(5, a.getTelephone());
                ps.setBoolean(6, a.isEstDefaut());
                ps.executeUpdate();
                try (ResultSet rs = ps.getGeneratedKeys()) {
                    if (rs.next()) {
                        a.setId(rs.getLong(1));
                    }
                }
            }
            return a;
        } catch (SQLException e) {
            throw new IllegalStateException("Erreur creation adresse : " + e.getMessage(), e);
        } finally {
            ConnectionPool.getInstance().releaseConnection(conn);
        }
    }

    @Override
    public List<Adresse> listerParUtilisateur(Long utilisateurId) {
        String sql = "SELECT id, utilisateur_id, libelle, rue, ville, telephone, est_defaut FROM adresse WHERE utilisateur_id = ? ORDER BY est_defaut DESC, id ASC";
        List<Adresse> liste = new ArrayList<>();
        Connection conn = null;
        try {
            conn = ConnectionPool.getInstance().getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setLong(1, utilisateurId);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        liste.add(mapper(rs));
                    }
                }
            }
            return liste;
        } catch (SQLException e) {
            throw new IllegalStateException("Erreur lecture adresses : " + e.getMessage(), e);
        } finally {
            ConnectionPool.getInstance().releaseConnection(conn);
        }
    }

    @Override
    public Optional<Adresse> trouverParId(Long id) {
        String sql = "SELECT id, utilisateur_id, libelle, rue, ville, telephone, est_defaut FROM adresse WHERE id = ?";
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
            throw new IllegalStateException("Erreur lecture adresse : " + e.getMessage(), e);
        } finally {
            ConnectionPool.getInstance().releaseConnection(conn);
        }
    }

    @Override
    public void definirParDefaut(Long utilisateurId, Long adresseId) {
        String resetSql = "UPDATE adresse SET est_defaut = FALSE WHERE utilisateur_id = ?";
        String setSql = "UPDATE adresse SET est_defaut = TRUE WHERE id = ? AND utilisateur_id = ?";
        Connection conn = null;
        try {
            conn = ConnectionPool.getInstance().getConnection();
            conn.setAutoCommit(false);
            try (PreparedStatement ps1 = conn.prepareStatement(resetSql);
                 PreparedStatement ps2 = conn.prepareStatement(setSql)) {
                ps1.setLong(1, utilisateurId);
                ps1.executeUpdate();
                ps2.setLong(1, adresseId);
                ps2.setLong(2, utilisateurId);
                ps2.executeUpdate();
                conn.commit();
            } catch (SQLException ex) {
                conn.rollback();
                throw ex;
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Erreur adresse par defaut : " + e.getMessage(), e);
        } finally {
            ConnectionPool.getInstance().releaseConnection(conn);
        }
    }

    @Override
    public void supprimer(Long id, Long utilisateurId) {
        String sql = "DELETE FROM adresse WHERE id = ? AND utilisateur_id = ?";
        Connection conn = null;
        try {
            conn = ConnectionPool.getInstance().getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setLong(1, id);
                ps.setLong(2, utilisateurId);
                ps.executeUpdate();
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Erreur suppression adresse : " + e.getMessage(), e);
        } finally {
            ConnectionPool.getInstance().releaseConnection(conn);
        }
    }

    private Adresse mapper(ResultSet rs) throws SQLException {
        Adresse a = new Adresse();
        a.setId(rs.getLong("id"));
        a.setUtilisateurId(rs.getLong("utilisateur_id"));
        a.setLibelle(rs.getString("libelle"));
        a.setRue(rs.getString("rue"));
        a.setVille(rs.getString("ville"));
        a.setTelephone(rs.getString("telephone"));
        a.setEstDefaut(rs.getBoolean("est_defaut"));
        return a;
    }
}
