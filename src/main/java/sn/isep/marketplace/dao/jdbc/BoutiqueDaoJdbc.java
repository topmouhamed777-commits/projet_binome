package sn.isep.marketplace.dao.jdbc;

import sn.isep.marketplace.dao.BoutiqueDao;
import sn.isep.marketplace.modele.Boutique;
import sn.isep.marketplace.modele.StatutBoutique;
import sn.isep.marketplace.util.ConnectionPool;

import java.math.BigDecimal;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class BoutiqueDaoJdbc implements BoutiqueDao {

    @Override
    public Boutique creer(Boutique b) {
        String sql = "INSERT INTO boutique (vendeur_id, nom, description, coordonnees_reversement, statut, taux_commission, date_creation) VALUES (?, ?, ?, ?, ?, ?, ?)";
        Connection conn = null;
        try {
            conn = ConnectionPool.getInstance().getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
                ps.setLong(1, b.getVendeurId());
                ps.setString(2, b.getNom());
                ps.setString(3, b.getDescription());
                ps.setString(4, b.getCoordonneesReversement());
                ps.setString(5, b.getStatut().name());
                if (b.getTauxCommission() != null) {
                    ps.setBigDecimal(6, b.getTauxCommission());
                } else {
                    ps.setNull(6, Types.DECIMAL);
                }
                ps.setTimestamp(7, Timestamp.valueOf(b.getDateCreation()));
                ps.executeUpdate();
                try (ResultSet rs = ps.getGeneratedKeys()) {
                    if (rs.next()) {
                        b.setId(rs.getLong(1));
                    }
                }
            }
            return b;
        } catch (SQLException e) {
            throw new IllegalStateException("Erreur creation boutique : " + e.getMessage(), e);
        } finally {
            ConnectionPool.getInstance().releaseConnection(conn);
        }
    }

    @Override
    public Optional<Boutique> trouverParId(Long id) {
        String sql = "SELECT id, vendeur_id, nom, description, coordonnees_reversement, statut, taux_commission, date_creation FROM boutique WHERE id = ?";
        return trouverUnique(sql, id);
    }

    @Override
    public Optional<Boutique> trouverParVendeurId(Long vendeurId) {
        String sql = "SELECT id, vendeur_id, nom, description, coordonnees_reversement, statut, taux_commission, date_creation FROM boutique WHERE vendeur_id = ?";
        return trouverUnique(sql, vendeurId);
    }

    private Optional<Boutique> trouverUnique(String sql, Long param) {
        Connection conn = null;
        try {
            conn = ConnectionPool.getInstance().getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setLong(1, param);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        return Optional.of(mapper(rs));
                    }
                }
            }
            return Optional.empty();
        } catch (SQLException e) {
            throw new IllegalStateException("Erreur lecture boutique : " + e.getMessage(), e);
        } finally {
            ConnectionPool.getInstance().releaseConnection(conn);
        }
    }

    @Override
    public List<Boutique> listerToutes(int limit, int offset) {
        String sql = "SELECT id, vendeur_id, nom, description, coordonnees_reversement, statut, taux_commission, date_creation FROM boutique ORDER BY id DESC LIMIT ? OFFSET ?";
        List<Boutique> liste = new ArrayList<>();
        Connection conn = null;
        try {
            conn = ConnectionPool.getInstance().getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setInt(1, Math.min(50, limit));
                ps.setInt(2, Math.max(0, offset));
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        liste.add(mapper(rs));
                    }
                }
            }
            return liste;
        } catch (SQLException e) {
            throw new IllegalStateException("Erreur liste boutiques : " + e.getMessage(), e);
        } finally {
            ConnectionPool.getInstance().releaseConnection(conn);
        }
    }

    @Override
    public List<Boutique> listerParStatut(StatutBoutique statut, int limit, int offset) {
        String sql = "SELECT id, vendeur_id, nom, description, coordonnees_reversement, statut, taux_commission, date_creation FROM boutique WHERE statut = ? ORDER BY id DESC LIMIT ? OFFSET ?";
        List<Boutique> liste = new ArrayList<>();
        Connection conn = null;
        try {
            conn = ConnectionPool.getInstance().getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, statut.name());
                ps.setInt(2, Math.min(50, limit));
                ps.setInt(3, Math.max(0, offset));
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        liste.add(mapper(rs));
                    }
                }
            }
            return liste;
        } catch (SQLException e) {
            throw new IllegalStateException("Erreur liste boutiques par statut : " + e.getMessage(), e);
        } finally {
            ConnectionPool.getInstance().releaseConnection(conn);
        }
    }

    @Override
    public void mettreAJourStatut(Connection conn, Long boutiqueId, StatutBoutique statut) {
        String sql = "UPDATE boutique SET statut = ? WHERE id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, statut.name());
            ps.setLong(2, boutiqueId);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new IllegalStateException("Erreur mise a jour statut boutique : " + e.getMessage(), e);
        }
    }

    @Override
    public void mettreAJourTauxCommission(Long boutiqueId, BigDecimal taux) {
        String sql = "UPDATE boutique SET taux_commission = ? WHERE id = ?";
        Connection conn = null;
        try {
            conn = ConnectionPool.getInstance().getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                if (taux != null) {
                    ps.setBigDecimal(1, taux);
                } else {
                    ps.setNull(1, Types.DECIMAL);
                }
                ps.setLong(2, boutiqueId);
                ps.executeUpdate();
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Erreur mise a jour commission boutique : " + e.getMessage(), e);
        } finally {
            ConnectionPool.getInstance().releaseConnection(conn);
        }
    }

    private Boutique mapper(ResultSet rs) throws SQLException {
        Boutique b = new Boutique();
        b.setId(rs.getLong("id"));
        b.setVendeurId(rs.getLong("vendeur_id"));
        b.setNom(rs.getString("nom"));
        b.setDescription(rs.getString("description"));
        b.setCoordonneesReversement(rs.getString("coordonnees_reversement"));
        b.setStatut(StatutBoutique.valueOf(rs.getString("statut")));
        b.setTauxCommission(rs.getBigDecimal("taux_commission"));
        Timestamp ts = rs.getTimestamp("date_creation");
        if (ts != null) {
            b.setDateCreation(ts.toLocalDateTime());
        }
        return b;
    }
}
