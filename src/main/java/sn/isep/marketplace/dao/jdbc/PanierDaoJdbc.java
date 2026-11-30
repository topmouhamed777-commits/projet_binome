package sn.isep.marketplace.dao.jdbc;

import sn.isep.marketplace.dao.PanierDao;
import sn.isep.marketplace.modele.PanierItem;
import sn.isep.marketplace.util.ConnectionPool;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class PanierDaoJdbc implements PanierDao {

    @Override
    public void ajouterOuMettreAJour(Long clientId, Long offreId, int quantite) {
        String sql = "INSERT INTO panier_item (client_id, offre_id, quantite) VALUES (?, ?, ?) " +
                "ON DUPLICATE KEY UPDATE quantite = VALUES(quantite)";
        Connection conn = null;
        try {
            conn = ConnectionPool.getInstance().getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setLong(1, clientId);
                ps.setLong(2, offreId);
                ps.setInt(3, quantite);
                ps.executeUpdate();
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Erreur mise a jour panier : " + e.getMessage(), e);
        } finally {
            ConnectionPool.getInstance().releaseConnection(conn);
        }
    }

    @Override
    public Optional<PanierItem> trouverItem(Long clientId, Long offreId) {
        String sql = "SELECT id, client_id, offre_id, quantite FROM panier_item WHERE client_id = ? AND offre_id = ?";
        Connection conn = null;
        try {
            conn = ConnectionPool.getInstance().getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setLong(1, clientId);
                ps.setLong(2, offreId);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        return Optional.of(mapper(rs));
                    }
                }
            }
            return Optional.empty();
        } catch (SQLException e) {
            throw new IllegalStateException("Erreur lecture panier : " + e.getMessage(), e);
        } finally {
            ConnectionPool.getInstance().releaseConnection(conn);
        }
    }

    @Override
    public List<PanierItem> listerParClient(Long clientId) {
        String sql = "SELECT id, client_id, offre_id, quantite FROM panier_item WHERE client_id = ? ORDER BY id ASC";
        List<PanierItem> liste = new ArrayList<>();
        Connection conn = null;
        try {
            conn = ConnectionPool.getInstance().getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setLong(1, clientId);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        liste.add(mapper(rs));
                    }
                }
            }
            return liste;
        } catch (SQLException e) {
            throw new IllegalStateException("Erreur liste panier : " + e.getMessage(), e);
        } finally {
            ConnectionPool.getInstance().releaseConnection(conn);
        }
    }

    @Override
    public void supprimerItem(Long clientId, Long offreId) {
        String sql = "DELETE FROM panier_item WHERE client_id = ? AND offre_id = ?";
        Connection conn = null;
        try {
            conn = ConnectionPool.getInstance().getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setLong(1, clientId);
                ps.setLong(2, offreId);
                ps.executeUpdate();
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Erreur suppression panier : " + e.getMessage(), e);
        } finally {
            ConnectionPool.getInstance().releaseConnection(conn);
        }
    }

    @Override
    public void viderPanier(Connection conn, Long clientId) {
        String sql = "DELETE FROM panier_item WHERE client_id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, clientId);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new IllegalStateException("Erreur vidage panier : " + e.getMessage(), e);
        }
    }

    private PanierItem mapper(ResultSet rs) throws SQLException {
        PanierItem p = new PanierItem();
        p.setId(rs.getLong("id"));
        p.setClientId(rs.getLong("client_id"));
        p.setOffreId(rs.getLong("offre_id"));
        p.setQuantite(rs.getInt("quantite"));
        return p;
    }
}
