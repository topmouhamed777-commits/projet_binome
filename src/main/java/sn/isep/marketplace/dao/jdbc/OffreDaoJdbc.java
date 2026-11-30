package sn.isep.marketplace.dao.jdbc;

import sn.isep.marketplace.dao.OffreDao;
import sn.isep.marketplace.modele.*;
import sn.isep.marketplace.util.ConnectionPool;

import java.sql.*;
import java.util.*;

public class OffreDaoJdbc implements OffreDao {

    @Override
    public Offre creer(Offre o) {
        String sql = "INSERT INTO offre (produit_id, boutique_id, prix, stock_physique, stock_reserve, seuil_alerte, etat, active, version) VALUES (?, ?, ?, ?, ?, ?, ?, ?, 0)";
        Connection conn = null;
        try {
            conn = ConnectionPool.getInstance().getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
                ps.setLong(1, o.getProduitId());
                ps.setLong(2, o.getBoutiqueId());
                ps.setBigDecimal(3, o.getPrix());
                ps.setInt(4, o.getStockPhysique());
                ps.setInt(5, o.getStockReserve());
                ps.setInt(6, o.getSeuilAlerte());
                ps.setString(7, o.getEtat().name());
                ps.setBoolean(8, o.isActive());
                ps.executeUpdate();
                try (ResultSet rs = ps.getGeneratedKeys()) {
                    if (rs.next()) {
                        o.setId(rs.getLong(1));
                    }
                }
            }
            return o;
        } catch (SQLException e) {
            throw new IllegalStateException("Erreur creation offre : " + e.getMessage(), e);
        } finally {
            ConnectionPool.getInstance().releaseConnection(conn);
        }
    }

    @Override
    public Optional<Offre> trouverParId(Long id) {
        String sql = "SELECT id, produit_id, boutique_id, prix, stock_physique, stock_reserve, seuil_alerte, etat, active, version FROM offre WHERE id = ?";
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
            throw new IllegalStateException("Erreur lecture offre : " + e.getMessage(), e);
        } finally {
            ConnectionPool.getInstance().releaseConnection(conn);
        }
    }

    @Override
    public Optional<Offre> trouverParIdPourMiseAJour(Connection conn, Long id) {
        String sql = "SELECT id, produit_id, boutique_id, prix, stock_physique, stock_reserve, seuil_alerte, etat, active, version FROM offre WHERE id = ? FOR UPDATE";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapper(rs));
                }
            }
            return Optional.empty();
        } catch (SQLException e) {
            throw new IllegalStateException("Erreur verrouillage offre : " + e.getMessage(), e);
        }
    }

    @Override
    public Optional<Offre> trouverParBoutiqueProduitEtat(Long boutiqueId, Long produitId, EtatProduit etat) {
        String sql = "SELECT id, produit_id, boutique_id, prix, stock_physique, stock_reserve, seuil_alerte, etat, active, version FROM offre WHERE boutique_id = ? AND produit_id = ? AND etat = ?";
        Connection conn = null;
        try {
            conn = ConnectionPool.getInstance().getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setLong(1, boutiqueId);
                ps.setLong(2, produitId);
                ps.setString(3, etat.name());
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        return Optional.of(mapper(rs));
                    }
                }
            }
            return Optional.empty();
        } catch (SQLException e) {
            throw new IllegalStateException("Erreur recherche offre : " + e.getMessage(), e);
        } finally {
            ConnectionPool.getInstance().releaseConnection(conn);
        }
    }

    @Override
    public List<Offre> listerParBoutique(Long boutiqueId, int limit, int offset) {
        String sql = "SELECT id, produit_id, boutique_id, prix, stock_physique, stock_reserve, seuil_alerte, etat, active, version FROM offre WHERE boutique_id = ? ORDER BY id DESC LIMIT ? OFFSET ?";
        List<Offre> liste = new ArrayList<>();
        Connection conn = null;
        try {
            conn = ConnectionPool.getInstance().getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setLong(1, boutiqueId);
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
            throw new IllegalStateException("Erreur liste offres boutique : " + e.getMessage(), e);
        } finally {
            ConnectionPool.getInstance().releaseConnection(conn);
        }
    }

    @Override
    public List<Offre> listerSousSeuilAlerte(Long boutiqueId) {
        String sql = "SELECT id, produit_id, boutique_id, prix, stock_physique, stock_reserve, seuil_alerte, etat, active, version FROM offre WHERE boutique_id = ? AND active = TRUE AND (stock_physique - stock_reserve) <= seuil_alerte ORDER BY (stock_physique - stock_reserve) ASC LIMIT 50";
        List<Offre> liste = new ArrayList<>();
        Connection conn = null;
        try {
            conn = ConnectionPool.getInstance().getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setLong(1, boutiqueId);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        liste.add(mapper(rs));
                    }
                }
            }
            return liste;
        } catch (SQLException e) {
            throw new IllegalStateException("Erreur offres sous seuil : " + e.getMessage(), e);
        } finally {
            ConnectionPool.getInstance().releaseConnection(conn);
        }
    }

    @Override
    public void mettreAJour(Offre o) {
        String sql = "UPDATE offre SET prix = ?, stock_physique = ?, stock_reserve = ?, seuil_alerte = ?, active = ?, version = version + 1 WHERE id = ?";
        Connection conn = null;
        try {
            conn = ConnectionPool.getInstance().getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setBigDecimal(1, o.getPrix());
                ps.setInt(2, o.getStockPhysique());
                ps.setInt(3, o.getStockReserve());
                ps.setInt(4, o.getSeuilAlerte());
                ps.setBoolean(5, o.isActive());
                ps.setLong(6, o.getId());
                ps.executeUpdate();
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Erreur mise a jour offre : " + e.getMessage(), e);
        } finally {
            ConnectionPool.getInstance().releaseConnection(conn);
        }
    }

    @Override
    public boolean mettreAJourStockOptimiste(Connection conn, Long offreId, int nouveauStockPhysique, int nouveauStockReserve, int versionAttendue) {
        String sql = "UPDATE offre SET stock_physique = ?, stock_reserve = ?, version = version + 1 WHERE id = ? AND version = ? AND ? >= ? AND ? >= 0";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, nouveauStockPhysique);
            ps.setInt(2, nouveauStockReserve);
            ps.setLong(3, offreId);
            ps.setInt(4, versionAttendue);
            ps.setInt(5, nouveauStockPhysique);
            ps.setInt(6, nouveauStockReserve);
            ps.setInt(7, nouveauStockReserve);
            return ps.executeUpdate() == 1;
        } catch (SQLException e) {
            throw new IllegalStateException("Erreur maj stock optimiste : " + e.getMessage(), e);
        }
    }

    @Override
    public void desactiverParBoutique(Connection conn, Long boutiqueId) {
        String sql = "UPDATE offre SET active = FALSE WHERE boutique_id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, boutiqueId);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new IllegalStateException("Erreur desactivation offres boutique : " + e.getMessage(), e);
        }
    }

    @Override
    public ResultatRecherche rechercherAvecFacettes(CritereRecherche c) {
        ResultatRecherche res = new ResultatRecherche();
        List<Object> params = new ArrayList<>();
        StringBuilder where = new StringBuilder(" WHERE o.active = TRUE AND b.statut = 'VALIDEE'");

        boolean hasMotCle = c.getMotCle() != null && !c.getMotCle().isBlank();
        if (hasMotCle) {
            where.append(" AND MATCH(p.nom, p.description) AGAINST (? IN BOOLEAN MODE)");
            params.add(construireMotCleFulltext(c.getMotCle()));
        }
        if (c.getCategorieId() != null) {
            where.append(" AND (p.categorie_id = ? OR c.parent_id = ?)");
            params.add(c.getCategorieId());
            params.add(c.getCategorieId());
        }
        if (c.getPrixMin() != null) {
            where.append(" AND o.prix >= ?");
            params.add(c.getPrixMin());
        }
        if (c.getPrixMax() != null) {
            where.append(" AND o.prix <= ?");
            params.add(c.getPrixMax());
        }
        if (c.getBoutiqueId() != null) {
            where.append(" AND o.boutique_id = ?");
            params.add(c.getBoutiqueId());
        }
        if (c.getMarque() != null && !c.getMarque().isBlank()) {
            where.append(" AND p.marque = ?");
            params.add(c.getMarque());
        }
        if (c.getCouleur() != null && !c.getCouleur().isBlank()) {
            where.append(" AND p.couleur = ?");
            params.add(c.getCouleur());
        }
        if (c.getTaille() != null && !c.getTaille().isBlank()) {
            where.append(" AND p.taille = ?");
            params.add(c.getTaille());
        }
        if (c.getMatiere() != null && !c.getMatiere().isBlank()) {
            where.append(" AND p.matiere = ?");
            params.add(c.getMatiere());
        }
        if (c.isDisponibleUniquement()) {
            where.append(" AND (o.stock_physique - o.stock_reserve) > 0");
        }
        if (c.getNoteMin() != null && c.getNoteMin() > 0) {
            where.append(" AND COALESCE((SELECT AVG(a.note) FROM avis a WHERE a.offre_id = o.id), 0) >= ?");
            params.add(c.getNoteMin());
        }

        String fromClause = " FROM offre o JOIN produit p ON o.produit_id = p.id JOIN boutique b ON o.boutique_id = b.id JOIN categorie c ON p.categorie_id = c.id";

        String orderBy;
        switch (c.getTri()) {
            case PRIX_CROISSANT -> orderBy = " ORDER BY o.prix ASC, o.id DESC";
            case PRIX_DECROISSANT -> orderBy = " ORDER BY o.prix DESC, o.id DESC";
            case PERTINENCE -> orderBy = hasMotCle
                    ? " ORDER BY MATCH(p.nom, p.description) AGAINST (? IN BOOLEAN MODE) DESC, o.id DESC"
                    : " ORDER BY o.id DESC";
            default -> orderBy = " ORDER BY o.id DESC";
        }

        Connection conn = null;
        try {
            conn = ConnectionPool.getInstance().getConnection();

            // 1. Total
            String countSql = "SELECT COUNT(*)" + fromClause + where;
            try (PreparedStatement ps = conn.prepareStatement(countSql)) {
                bindParams(ps, params);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        res.setTotal(rs.getLong(1));
                    }
                }
            }

            // 2. Page de resultats (sans N+1 grace aux jointures)
            String selectSql = "SELECT o.id AS offre_id, p.id AS produit_id, p.nom AS nom_produit, p.description, p.marque, " +
                    "c.id AS categorie_id, c.nom AS nom_categorie, p.couleur, p.taille, p.matiere, " +
                    "b.id AS boutique_id, b.nom AS nom_boutique, o.prix, (o.stock_physique - o.stock_reserve) AS stock_dispo, o.etat, " +
                    "COALESCE((SELECT AVG(a.note) FROM avis a WHERE a.offre_id = o.id), 0) AS note_moyenne" +
                    fromClause + where + orderBy + " LIMIT ? OFFSET ?";
            List<Object> selectParams = new ArrayList<>(params);
            if (c.getTri() == CritereRecherche.Tri.PERTINENCE && hasMotCle) {
                selectParams.add(construireMotCleFulltext(c.getMotCle()));
            }
            selectParams.add(c.getTaillePage());
            selectParams.add(c.getPage() * c.getTaillePage());

            try (PreparedStatement ps = conn.prepareStatement(selectSql)) {
                bindParams(ps, selectParams);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        res.getOffres().add(mapperVue(rs));
                    }
                }
            }

            // 3. Comptages de facettes
            res.getFacettes().put("Categorie", chargerFacette(conn, "c.nom", fromClause, where, params));
            res.getFacettes().put("Marque", chargerFacette(conn, "p.marque", fromClause, where, params));
            res.getFacettes().put("Couleur", chargerFacette(conn, "p.couleur", fromClause, where, params));
            res.getFacettes().put("Etat", chargerFacette(conn, "o.etat", fromClause, where, params));

            return res;
        } catch (SQLException e) {
            throw new IllegalStateException("Erreur recherche a facettes : " + e.getMessage(), e);
        } finally {
            ConnectionPool.getInstance().releaseConnection(conn);
        }
    }

    private List<FacetteValeur> chargerFacette(Connection conn, String colonne, String fromClause, StringBuilder where, List<Object> params) throws SQLException {
        String sql = "SELECT " + colonne + " AS val, COUNT(*) AS nb" + fromClause + where +
                " AND " + colonne + " IS NOT NULL GROUP BY " + colonne + " ORDER BY nb DESC LIMIT 15";
        List<FacetteValeur> liste = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            bindParams(ps, params);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String val = rs.getString("val");
                    if (val != null && !val.isBlank()) {
                        liste.add(new FacetteValeur(val, rs.getLong("nb")));
                    }
                }
            }
        }
        return liste;
    }

    @Override
    public List<CatalogueOffreVue> listerParCurseur(Long curseurId, int limit) {
        String sql = "SELECT o.id AS offre_id, p.id AS produit_id, p.nom AS nom_produit, p.description, p.marque, " +
                "c.id AS categorie_id, c.nom AS nom_categorie, p.couleur, p.taille, p.matiere, " +
                "b.id AS boutique_id, b.nom AS nom_boutique, o.prix, (o.stock_physique - o.stock_reserve) AS stock_dispo, o.etat, " +
                "0 AS note_moyenne " +
                "FROM offre o JOIN produit p ON o.produit_id = p.id JOIN boutique b ON o.boutique_id = b.id JOIN categorie c ON p.categorie_id = c.id " +
                "WHERE o.active = TRUE AND (? IS NULL OR o.id < ?) ORDER BY o.id DESC LIMIT ?";
        List<CatalogueOffreVue> liste = new ArrayList<>();
        Connection conn = null;
        try {
            conn = ConnectionPool.getInstance().getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                if (curseurId == null) {
                    ps.setNull(1, Types.BIGINT);
                    ps.setNull(2, Types.BIGINT);
                } else {
                    ps.setLong(1, curseurId);
                    ps.setLong(2, curseurId);
                }
                ps.setInt(3, Math.min(50, limit));
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        liste.add(mapperVue(rs));
                    }
                }
            }
            return liste;
        } catch (SQLException e) {
            throw new IllegalStateException("Erreur pagination curseur : " + e.getMessage(), e);
        } finally {
            ConnectionPool.getInstance().releaseConnection(conn);
        }
    }

    @Override
    public List<CatalogueOffreVue> listerParOffset(int limit, int offset) {
        String sql = "SELECT o.id AS offre_id, p.id AS produit_id, p.nom AS nom_produit, p.description, p.marque, " +
                "c.id AS categorie_id, c.nom AS nom_categorie, p.couleur, p.taille, p.matiere, " +
                "b.id AS boutique_id, b.nom AS nom_boutique, o.prix, (o.stock_physique - o.stock_reserve) AS stock_dispo, o.etat, " +
                "0 AS note_moyenne " +
                "FROM offre o JOIN produit p ON o.produit_id = p.id JOIN boutique b ON o.boutique_id = b.id JOIN categorie c ON p.categorie_id = c.id " +
                "WHERE o.active = TRUE ORDER BY o.id DESC LIMIT ? OFFSET ?";
        List<CatalogueOffreVue> liste = new ArrayList<>();
        Connection conn = null;
        try {
            conn = ConnectionPool.getInstance().getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setInt(1, Math.min(50, limit));
                ps.setInt(2, Math.max(0, offset));
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        liste.add(mapperVue(rs));
                    }
                }
            }
            return liste;
        } catch (SQLException e) {
            throw new IllegalStateException("Erreur pagination offset : " + e.getMessage(), e);
        } finally {
            ConnectionPool.getInstance().releaseConnection(conn);
        }
    }

    @Override
    public Optional<CatalogueOffreVue> trouverVueParOffreId(Long offreId) {
        String sql = "SELECT o.id AS offre_id, p.id AS produit_id, p.nom AS nom_produit, p.description, p.marque, " +
                "c.id AS categorie_id, c.nom AS nom_categorie, p.couleur, p.taille, p.matiere, " +
                "b.id AS boutique_id, b.nom AS nom_boutique, o.prix, (o.stock_physique - o.stock_reserve) AS stock_dispo, o.etat, " +
                "COALESCE((SELECT AVG(a.note) FROM avis a WHERE a.offre_id = o.id), 0) AS note_moyenne " +
                "FROM offre o JOIN produit p ON o.produit_id = p.id JOIN boutique b ON o.boutique_id = b.id JOIN categorie c ON p.categorie_id = c.id " +
                "WHERE o.id = ?";
        Connection conn = null;
        try {
            conn = ConnectionPool.getInstance().getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setLong(1, offreId);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        return Optional.of(mapperVue(rs));
                    }
                }
            }
            return Optional.empty();
        } catch (SQLException e) {
            throw new IllegalStateException("Erreur lecture fiche offre : " + e.getMessage(), e);
        } finally {
            ConnectionPool.getInstance().releaseConnection(conn);
        }
    }

    private String construireMotCleFulltext(String raw) {
        String clean = raw.trim().replaceAll("[+\\-><()~*\"@]+", " ");
        String[] tokens = clean.split("\\s+");
        StringBuilder sb = new StringBuilder();
        for (String t : tokens) {
            if (!t.isBlank()) {
                sb.append("+").append(t).append("* ");
            }
        }
        return sb.toString().trim();
    }

    private void bindParams(PreparedStatement ps, List<Object> params) throws SQLException {
        for (int i = 0; i < params.size(); i++) {
            ps.setObject(i + 1, params.get(i));
        }
    }

    private Offre mapper(ResultSet rs) throws SQLException {
        Offre o = new Offre();
        o.setId(rs.getLong("id"));
        o.setProduitId(rs.getLong("produit_id"));
        o.setBoutiqueId(rs.getLong("boutique_id"));
        o.setPrix(rs.getBigDecimal("prix"));
        o.setStockPhysique(rs.getInt("stock_physique"));
        o.setStockReserve(rs.getInt("stock_reserve"));
        o.setSeuilAlerte(rs.getInt("seuil_alerte"));
        o.setEtat(EtatProduit.valueOf(rs.getString("etat")));
        o.setActive(rs.getBoolean("active"));
        o.setVersion(rs.getInt("version"));
        return o;
    }

    private CatalogueOffreVue mapperVue(ResultSet rs) throws SQLException {
        CatalogueOffreVue v = new CatalogueOffreVue();
        v.setOffreId(rs.getLong("offre_id"));
        v.setProduitId(rs.getLong("produit_id"));
        v.setNomProduit(rs.getString("nom_produit"));
        v.setDescription(rs.getString("description"));
        v.setMarque(rs.getString("marque"));
        v.setCategorieId(rs.getLong("categorie_id"));
        v.setNomCategorie(rs.getString("nom_categorie"));
        v.setCouleur(rs.getString("couleur"));
        v.setTaille(rs.getString("taille"));
        v.setMatiere(rs.getString("matiere"));
        v.setBoutiqueId(rs.getLong("boutique_id"));
        v.setNomBoutique(rs.getString("nom_boutique"));
        v.setPrix(rs.getBigDecimal("prix"));
        v.setStockDisponible(rs.getInt("stock_dispo"));
        v.setEtat(EtatProduit.valueOf(rs.getString("etat")));
        v.setNoteMoyenne(rs.getDouble("note_moyenne"));
        return v;
    }
}
