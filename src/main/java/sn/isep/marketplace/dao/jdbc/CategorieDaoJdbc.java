package sn.isep.marketplace.dao.jdbc;

import sn.isep.marketplace.dao.CategorieDao;
import sn.isep.marketplace.modele.Categorie;
import sn.isep.marketplace.util.ConnectionPool;

import java.math.BigDecimal;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class CategorieDaoJdbc implements CategorieDao {

    @Override
    public Categorie creer(Categorie c) {
        String sql = "INSERT INTO categorie (nom, parent_id, taux_commission) VALUES (?, ?, ?)";
        Connection conn = null;
        try {
            conn = ConnectionPool.getInstance().getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
                ps.setString(1, c.getNom());
                if (c.getParentId() != null) {
                    ps.setLong(2, c.getParentId());
                } else {
                    ps.setNull(2, Types.BIGINT);
                }
                if (c.getTauxCommission() != null) {
                    ps.setBigDecimal(3, c.getTauxCommission());
                } else {
                    ps.setNull(3, Types.DECIMAL);
                }
                ps.executeUpdate();
                try (ResultSet rs = ps.getGeneratedKeys()) {
                    if (rs.next()) {
                        c.setId(rs.getLong(1));
                    }
                }
            }
            return c;
        } catch (SQLException e) {
            throw new IllegalStateException("Erreur creation categorie : " + e.getMessage(), e);
        } finally {
            ConnectionPool.getInstance().releaseConnection(conn);
        }
    }

    @Override
    public Optional<Categorie> trouverParId(Long id) {
        String sql = "SELECT id, nom, parent_id, taux_commission FROM categorie WHERE id = ?";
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
            throw new IllegalStateException("Erreur lecture categorie : " + e.getMessage(), e);
        } finally {
            ConnectionPool.getInstance().releaseConnection(conn);
        }
    }

    @Override
    public List<Categorie> listerToutes() {
        String sql = "SELECT id, nom, parent_id, taux_commission FROM categorie ORDER BY COALESCE(parent_id, 0), nom";
        List<Categorie> liste = new ArrayList<>();
        Connection conn = null;
        try {
            conn = ConnectionPool.getInstance().getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql);
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    liste.add(mapper(rs));
                }
            }
            return liste;
        } catch (SQLException e) {
            throw new IllegalStateException("Erreur liste categories : " + e.getMessage(), e);
        } finally {
            ConnectionPool.getInstance().releaseConnection(conn);
        }
    }

    @Override
    public void mettreAJourTauxCommission(Long categorieId, BigDecimal taux) {
        String sql = "UPDATE categorie SET taux_commission = ? WHERE id = ?";
        Connection conn = null;
        try {
            conn = ConnectionPool.getInstance().getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                if (taux != null) {
                    ps.setBigDecimal(1, taux);
                } else {
                    ps.setNull(1, Types.DECIMAL);
                }
                ps.setLong(2, categorieId);
                ps.executeUpdate();
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Erreur maj taux categorie : " + e.getMessage(), e);
        } finally {
            ConnectionPool.getInstance().releaseConnection(conn);
        }
    }

    private Categorie mapper(ResultSet rs) throws SQLException {
        long p = rs.getLong("parent_id");
        Long parentId = rs.wasNull() ? null : p;
        return new Categorie(
                rs.getLong("id"),
                rs.getString("nom"),
                parentId,
                rs.getBigDecimal("taux_commission")
        );
    }
}
