package sn.isep.marketplace.dao.jdbc;

import sn.isep.marketplace.dao.ProduitDao;
import sn.isep.marketplace.modele.Produit;
import sn.isep.marketplace.util.ConnectionPool;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class ProduitDaoJdbc implements ProduitDao {

    @Override
    public Produit creer(Produit p) {
        String sql = "INSERT INTO produit (nom, description, marque, categorie_id, couleur, taille, matiere, date_creation) VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
        Connection conn = null;
        try {
            conn = ConnectionPool.getInstance().getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
                ps.setString(1, p.getNom());
                ps.setString(2, p.getDescription());
                ps.setString(3, p.getMarque());
                ps.setLong(4, p.getCategorieId());
                ps.setString(5, p.getCouleur());
                ps.setString(6, p.getTaille());
                ps.setString(7, p.getMatiere());
                ps.setTimestamp(8, Timestamp.valueOf(p.getDateCreation()));
                ps.executeUpdate();
                try (ResultSet rs = ps.getGeneratedKeys()) {
                    if (rs.next()) {
                        p.setId(rs.getLong(1));
                    }
                }
            }
            return p;
        } catch (SQLException e) {
            throw new IllegalStateException("Erreur creation produit : " + e.getMessage(), e);
        } finally {
            ConnectionPool.getInstance().releaseConnection(conn);
        }
    }

    @Override
    public Optional<Produit> trouverParId(Long id) {
        String sql = "SELECT id, nom, description, marque, categorie_id, couleur, taille, matiere, date_creation FROM produit WHERE id = ?";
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
            throw new IllegalStateException("Erreur lecture produit : " + e.getMessage(), e);
        } finally {
            ConnectionPool.getInstance().releaseConnection(conn);
        }
    }

    @Override
    public List<Produit> lister(int limit, int offset) {
        String sql = "SELECT id, nom, description, marque, categorie_id, couleur, taille, matiere, date_creation FROM produit ORDER BY id DESC LIMIT ? OFFSET ?";
        List<Produit> liste = new ArrayList<>();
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
            throw new IllegalStateException("Erreur liste produits : " + e.getMessage(), e);
        } finally {
            ConnectionPool.getInstance().releaseConnection(conn);
        }
    }

    private Produit mapper(ResultSet rs) throws SQLException {
        Produit p = new Produit();
        p.setId(rs.getLong("id"));
        p.setNom(rs.getString("nom"));
        p.setDescription(rs.getString("description"));
        p.setMarque(rs.getString("marque"));
        p.setCategorieId(rs.getLong("categorie_id"));
        p.setCouleur(rs.getString("couleur"));
        p.setTaille(rs.getString("taille"));
        p.setMatiere(rs.getString("matiere"));
        Timestamp ts = rs.getTimestamp("date_creation");
        if (ts != null) {
            p.setDateCreation(ts.toLocalDateTime());
        }
        return p;
    }
}
