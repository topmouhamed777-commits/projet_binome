package sn.isep.marketplace.dao.jdbc;

import sn.isep.marketplace.dao.AvisDao;
import sn.isep.marketplace.modele.Avis;
import sn.isep.marketplace.util.ConnectionPool;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class AvisDaoJdbc implements AvisDao {

    @Override
    public Avis creer(Avis a) {
        String sql = "INSERT INTO avis (ligne_commande_id, client_id, offre_id, note, commentaire, date_avis) VALUES (?, ?, ?, ?, ?, ?)";
        Connection conn = null;
        try {
            conn = ConnectionPool.getInstance().getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
                ps.setLong(1, a.getLigneCommandeId());
                ps.setLong(2, a.getClientId());
                ps.setLong(3, a.getOffreId());
                ps.setInt(4, a.getNote());
                ps.setString(5, a.getCommentaire());
                ps.setTimestamp(6, Timestamp.valueOf(a.getDateAvis()));
                ps.executeUpdate();
                try (ResultSet rs = ps.getGeneratedKeys()) {
                    if (rs.next()) {
                        a.setId(rs.getLong(1));
                    }
                }
            }
            return a;
        } catch (SQLException e) {
            throw new IllegalStateException("Erreur creation avis : " + e.getMessage(), e);
        } finally {
            ConnectionPool.getInstance().releaseConnection(conn);
        }
    }

    @Override
    public boolean existePourLigne(Long ligneCommandeId) {
        String sql = "SELECT 1 FROM avis WHERE ligne_commande_id = ?";
        Connection conn = null;
        try {
            conn = ConnectionPool.getInstance().getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setLong(1, ligneCommandeId);
                try (ResultSet rs = ps.executeQuery()) {
                    return rs.next();
                }
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Erreur verification avis : " + e.getMessage(), e);
        } finally {
            ConnectionPool.getInstance().releaseConnection(conn);
        }
    }

    @Override
    public List<Avis> listerParOffre(Long offreId, int limit, int offset) {
        String sql = "SELECT id, ligne_commande_id, client_id, offre_id, note, commentaire, date_avis FROM avis WHERE offre_id = ? ORDER BY date_avis DESC LIMIT ? OFFSET ?";
        List<Avis> liste = new ArrayList<>();
        Connection conn = null;
        try {
            conn = ConnectionPool.getInstance().getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setLong(1, offreId);
                ps.setInt(2, Math.min(50, limit));
                ps.setInt(3, Math.max(0, offset));
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        Avis a = new Avis();
                        a.setId(rs.getLong("id"));
                        a.setLigneCommandeId(rs.getLong("ligne_commande_id"));
                        a.setClientId(rs.getLong("client_id"));
                        a.setOffreId(rs.getLong("offre_id"));
                        a.setNote(rs.getInt("note"));
                        a.setCommentaire(rs.getString("commentaire"));
                        a.setDateAvis(rs.getTimestamp("date_avis").toLocalDateTime());
                        liste.add(a);
                    }
                }
            }
            return liste;
        } catch (SQLException e) {
            throw new IllegalStateException("Erreur lecture avis : " + e.getMessage(), e);
        } finally {
            ConnectionPool.getInstance().releaseConnection(conn);
        }
    }
}
