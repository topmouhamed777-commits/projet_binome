package sn.isep.marketplace.dao.jdbc;

import sn.isep.marketplace.dao.MouvementStockDao;
import sn.isep.marketplace.modele.MouvementStock;
import sn.isep.marketplace.modele.TypeMouvement;
import sn.isep.marketplace.util.ConnectionPool;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class MouvementStockDaoJdbc implements MouvementStockDao {

    @Override
    public void enregistrer(Connection conn, MouvementStock mvt) {
        String sql = "INSERT INTO mouvement_stock (offre_id, type_mouvement, quantite, commentaire, date_mouvement) VALUES (?, ?, ?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, mvt.getOffreId());
            ps.setString(2, mvt.getTypeMouvement().name());
            ps.setInt(3, mvt.getQuantite());
            ps.setString(4, mvt.getCommentaire());
            ps.setTimestamp(5, Timestamp.valueOf(mvt.getDateMouvement()));
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) {
                    mvt.setId(rs.getLong(1));
                }
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Erreur enregistrement mouvement stock : " + e.getMessage(), e);
        }
    }

    @Override
    public List<MouvementStock> listerParOffre(Long offreId, int limit, int offset) {
        String sql = "SELECT id, offre_id, type_mouvement, quantite, commentaire, date_mouvement FROM mouvement_stock WHERE offre_id = ? ORDER BY date_mouvement DESC, id DESC LIMIT ? OFFSET ?";
        List<MouvementStock> liste = new ArrayList<>();
        Connection conn = null;
        try {
            conn = ConnectionPool.getInstance().getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setLong(1, offreId);
                ps.setInt(2, Math.min(50, limit));
                ps.setInt(3, Math.max(0, offset));
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        MouvementStock m = new MouvementStock();
                        m.setId(rs.getLong("id"));
                        m.setOffreId(rs.getLong("offre_id"));
                        m.setTypeMouvement(TypeMouvement.valueOf(rs.getString("type_mouvement")));
                        m.setQuantite(rs.getInt("quantite"));
                        m.setCommentaire(rs.getString("commentaire"));
                        m.setDateMouvement(rs.getTimestamp("date_mouvement").toLocalDateTime());
                        liste.add(m);
                    }
                }
            }
            return liste;
        } catch (SQLException e) {
            throw new IllegalStateException("Erreur lecture mouvements stock : " + e.getMessage(), e);
        } finally {
            ConnectionPool.getInstance().releaseConnection(conn);
        }
    }
}
