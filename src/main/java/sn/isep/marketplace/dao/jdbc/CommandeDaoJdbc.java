package sn.isep.marketplace.dao.jdbc;

import sn.isep.marketplace.dao.CommandeDao;
import sn.isep.marketplace.modele.*;
import sn.isep.marketplace.util.ConnectionPool;

import java.sql.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class CommandeDaoJdbc implements CommandeDao {

    @Override
    public Commande creerCommande(Connection conn, Commande c) {
        String sql = "INSERT INTO commande (reference, client_id, adresse_livraison, statut, montant_total, date_creation, date_expiration) VALUES (?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, c.getReference());
            ps.setLong(2, c.getClientId());
            ps.setString(3, c.getAdresseLivraison());
            ps.setString(4, c.getStatut().name());
            ps.setBigDecimal(5, c.getMontantTotal());
            ps.setTimestamp(6, Timestamp.valueOf(c.getDateCreation()));
            ps.setTimestamp(7, Timestamp.valueOf(c.getDateExpiration()));
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) {
                    c.setId(rs.getLong(1));
                }
            }
            return c;
        } catch (SQLException e) {
            throw new IllegalStateException("Erreur creation commande : " + e.getMessage(), e);
        }
    }

    @Override
    public SousCommande creerSousCommande(Connection conn, SousCommande sc) {
        String sql = "INSERT INTO sous_commande (commande_id, boutique_id, statut, sous_total, commission_totale, net_vendeur, date_creation) VALUES (?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, sc.getCommandeId());
            ps.setLong(2, sc.getBoutiqueId());
            ps.setString(3, sc.getStatut().name());
            ps.setBigDecimal(4, sc.getSousTotal());
            ps.setBigDecimal(5, sc.getCommissionTotale());
            ps.setBigDecimal(6, sc.getNetVendeur());
            ps.setTimestamp(7, Timestamp.valueOf(sc.getDateCreation()));
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) {
                    sc.setId(rs.getLong(1));
                }
            }
            return sc;
        } catch (SQLException e) {
            throw new IllegalStateException("Erreur creation sous-commande : " + e.getMessage(), e);
        }
    }

    @Override
    public void creerLignesBatch(Connection conn, List<LigneCommande> lignes) {
        String sql = "INSERT INTO ligne_commande (sous_commande_id, offre_id, nom_produit_snapshot, prix_unitaire, quantite, taux_commission, montant_commission, montant_net_vendeur) VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            for (LigneCommande lc : lignes) {
                ps.setLong(1, lc.getSousCommandeId());
                ps.setLong(2, lc.getOffreId());
                ps.setString(3, lc.getNomProduitSnapshot());
                ps.setBigDecimal(4, lc.getPrixUnitaire());
                ps.setInt(5, lc.getQuantite());
                ps.setBigDecimal(6, lc.getTauxCommission());
                ps.setBigDecimal(7, lc.getMontantCommission());
                ps.setBigDecimal(8, lc.getMontantNetVendeur());
                ps.addBatch();
            }
            ps.executeBatch();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                int idx = 0;
                while (rs.next() && idx < lignes.size()) {
                    lignes.get(idx++).setId(rs.getLong(1));
                }
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Erreur creation lignes commande : " + e.getMessage(), e);
        }
    }

    @Override
    public Optional<Commande> trouverParId(Long commandeId) {
        Connection conn = null;
        try {
            conn = ConnectionPool.getInstance().getConnection();
            return trouverParId(conn, commandeId);
        } catch (SQLException e) {
            throw new IllegalStateException("Erreur lecture commande : " + e.getMessage(), e);
        } finally {
            ConnectionPool.getInstance().releaseConnection(conn);
        }
    }

    @Override
    public Optional<Commande> trouverParId(Connection conn, Long commandeId) {
        String sql = "SELECT id, reference, client_id, adresse_livraison, statut, montant_total, date_creation, date_expiration FROM commande WHERE id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, commandeId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    Commande c = mapperCommande(rs);
                    c.setSousCommandes(listerSousCommandesParCommande(conn, c.getId()));
                    return Optional.of(c);
                }
            }
            return Optional.empty();
        } catch (SQLException e) {
            throw new IllegalStateException("Erreur lecture commande : " + e.getMessage(), e);
        }
    }

    @Override
    public List<Commande> listerParClient(Long clientId, int limit, int offset) {
        String sql = "SELECT id, reference, client_id, adresse_livraison, statut, montant_total, date_creation, date_expiration FROM commande WHERE client_id = ? ORDER BY date_creation DESC, id DESC LIMIT ? OFFSET ?";
        List<Commande> liste = new ArrayList<>();
        Connection conn = null;
        try {
            conn = ConnectionPool.getInstance().getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setLong(1, clientId);
                ps.setInt(2, Math.min(50, limit));
                ps.setInt(3, Math.max(0, offset));
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        Commande c = mapperCommande(rs);
                        c.setSousCommandes(listerSousCommandesParCommande(conn, c.getId()));
                        liste.add(c);
                    }
                }
            }
            return liste;
        } catch (SQLException e) {
            throw new IllegalStateException("Erreur liste commandes client : " + e.getMessage(), e);
        } finally {
            ConnectionPool.getInstance().releaseConnection(conn);
        }
    }

    @Override
    public List<Commande> listerCommandesExpirees(Connection conn, LocalDateTime maintenant) {
        String sql = "SELECT id, reference, client_id, adresse_livraison, statut, montant_total, date_creation, date_expiration FROM commande WHERE statut = 'EN_ATTENTE' AND date_expiration < ?";
        List<Commande> liste = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setTimestamp(1, Timestamp.valueOf(maintenant));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Commande c = mapperCommande(rs);
                    c.setSousCommandes(listerSousCommandesParCommande(conn, c.getId()));
                    liste.add(c);
                }
            }
            return liste;
        } catch (SQLException e) {
            throw new IllegalStateException("Erreur lecture commandes expirees : " + e.getMessage(), e);
        }
    }

    @Override
    public Optional<SousCommande> trouverSousCommandeParId(Long scId) {
        Connection conn = null;
        try {
            conn = ConnectionPool.getInstance().getConnection();
            return trouverSousCommandeParId(conn, scId);
        } catch (SQLException e) {
            throw new IllegalStateException("Erreur lecture sous-commande : " + e.getMessage(), e);
        } finally {
            ConnectionPool.getInstance().releaseConnection(conn);
        }
    }

    @Override
    public Optional<SousCommande> trouverSousCommandeParId(Connection conn, Long scId) {
        String sql = "SELECT sc.id, sc.commande_id, sc.boutique_id, b.nom AS nom_boutique, sc.statut, sc.sous_total, sc.commission_totale, sc.net_vendeur, sc.date_creation " +
                "FROM sous_commande sc JOIN boutique b ON sc.boutique_id = b.id WHERE sc.id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, scId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    SousCommande sc = mapperSousCommande(rs);
                    sc.setLignes(listerLignesParSousCommande(conn, sc.getId()));
                    return Optional.of(sc);
                }
            }
            return Optional.empty();
        } catch (SQLException e) {
            throw new IllegalStateException("Erreur lecture sous-commande : " + e.getMessage(), e);
        }
    }

    @Override
    public List<SousCommande> listerSousCommandesParCommande(Connection conn, Long commandeId) {
        String sql = "SELECT sc.id, sc.commande_id, sc.boutique_id, b.nom AS nom_boutique, sc.statut, sc.sous_total, sc.commission_totale, sc.net_vendeur, sc.date_creation " +
                "FROM sous_commande sc JOIN boutique b ON sc.boutique_id = b.id WHERE sc.commande_id = ? ORDER BY sc.id ASC";
        List<SousCommande> liste = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, commandeId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    SousCommande sc = mapperSousCommande(rs);
                    sc.setLignes(listerLignesParSousCommande(conn, sc.getId()));
                    liste.add(sc);
                }
            }
            return liste;
        } catch (SQLException e) {
            throw new IllegalStateException("Erreur liste sous-commandes : " + e.getMessage(), e);
        }
    }

    @Override
    public List<SousCommande> listerSousCommandesParBoutique(Long boutiqueId, int limit, int offset) {
        String sql = "SELECT sc.id, sc.commande_id, sc.boutique_id, b.nom AS nom_boutique, sc.statut, sc.sous_total, sc.commission_totale, sc.net_vendeur, sc.date_creation " +
                "FROM sous_commande sc JOIN boutique b ON sc.boutique_id = b.id WHERE sc.boutique_id = ? ORDER BY sc.date_creation DESC, sc.id DESC LIMIT ? OFFSET ?";
        List<SousCommande> liste = new ArrayList<>();
        Connection conn = null;
        try {
            conn = ConnectionPool.getInstance().getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setLong(1, boutiqueId);
                ps.setInt(2, Math.min(50, limit));
                ps.setInt(3, Math.max(0, offset));
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        SousCommande sc = mapperSousCommande(rs);
                        sc.setLignes(listerLignesParSousCommande(conn, sc.getId()));
                        liste.add(sc);
                    }
                }
            }
            return liste;
        } catch (SQLException e) {
            throw new IllegalStateException("Erreur liste sous-commandes boutique : " + e.getMessage(), e);
        } finally {
            ConnectionPool.getInstance().releaseConnection(conn);
        }
    }

    @Override
    public List<SousCommande> listerSousCommandesBoutiquePeriode(Long boutiqueId, LocalDateTime debut, LocalDateTime fin) {
        String sql = "SELECT sc.id, sc.commande_id, sc.boutique_id, b.nom AS nom_boutique, sc.statut, sc.sous_total, sc.commission_totale, sc.net_vendeur, sc.date_creation " +
                "FROM sous_commande sc JOIN boutique b ON sc.boutique_id = b.id " +
                "WHERE sc.boutique_id = ? AND sc.statut IN ('PAYEE','EN_PREPARATION','EXPEDIEE','LIVREE') " +
                "AND sc.date_creation BETWEEN ? AND ? ORDER BY sc.date_creation DESC";
        List<SousCommande> liste = new ArrayList<>();
        Connection conn = null;
        try {
            conn = ConnectionPool.getInstance().getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setLong(1, boutiqueId);
                ps.setTimestamp(2, Timestamp.valueOf(debut));
                ps.setTimestamp(3, Timestamp.valueOf(fin));
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        liste.add(mapperSousCommande(rs));
                    }
                }
            }
            return liste;
        } catch (SQLException e) {
            throw new IllegalStateException("Erreur releve sous-commandes : " + e.getMessage(), e);
        } finally {
            ConnectionPool.getInstance().releaseConnection(conn);
        }
    }

    @Override
    public List<LigneCommande> listerLignesParSousCommande(Connection conn, Long scId) {
        String sql = "SELECT id, sous_commande_id, offre_id, nom_produit_snapshot, prix_unitaire, quantite, taux_commission, montant_commission, montant_net_vendeur FROM ligne_commande WHERE sous_commande_id = ?";
        List<LigneCommande> liste = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, scId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    LigneCommande lc = new LigneCommande();
                    lc.setId(rs.getLong("id"));
                    lc.setSousCommandeId(rs.getLong("sous_commande_id"));
                    lc.setOffreId(rs.getLong("offre_id"));
                    lc.setNomProduitSnapshot(rs.getString("nom_produit_snapshot"));
                    lc.setPrixUnitaire(rs.getBigDecimal("prix_unitaire"));
                    lc.setQuantite(rs.getInt("quantite"));
                    lc.setTauxCommission(rs.getBigDecimal("taux_commission"));
                    lc.setMontantCommission(rs.getBigDecimal("montant_commission"));
                    lc.setMontantNetVendeur(rs.getBigDecimal("montant_net_vendeur"));
                    liste.add(lc);
                }
            }
            return liste;
        } catch (SQLException e) {
            throw new IllegalStateException("Erreur lecture lignes commande : " + e.getMessage(), e);
        }
    }

    @Override
    public void mettreAJourStatutCommande(Connection conn, Long commandeId, StatutCommande statut) {
        String sql = "UPDATE commande SET statut = ? WHERE id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, statut.name());
            ps.setLong(2, commandeId);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new IllegalStateException("Erreur maj statut commande : " + e.getMessage(), e);
        }
    }

    @Override
    public void mettreAJourStatutSousCommande(Connection conn, Long scId, StatutCommande statut) {
        String sql = "UPDATE sous_commande SET statut = ? WHERE id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, statut.name());
            ps.setLong(2, scId);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new IllegalStateException("Erreur maj statut sous-commande : " + e.getMessage(), e);
        }
    }

    private Commande mapperCommande(ResultSet rs) throws SQLException {
        Commande c = new Commande();
        c.setId(rs.getLong("id"));
        c.setReference(rs.getString("reference"));
        c.setClientId(rs.getLong("client_id"));
        c.setAdresseLivraison(rs.getString("adresse_livraison"));
        c.setStatut(StatutCommande.valueOf(rs.getString("statut")));
        c.setMontantTotal(rs.getBigDecimal("montant_total"));
        c.setDateCreation(rs.getTimestamp("date_creation").toLocalDateTime());
        c.setDateExpiration(rs.getTimestamp("date_expiration").toLocalDateTime());
        return c;
    }

    private SousCommande mapperSousCommande(ResultSet rs) throws SQLException {
        SousCommande sc = new SousCommande();
        sc.setId(rs.getLong("id"));
        sc.setCommandeId(rs.getLong("commande_id"));
        sc.setBoutiqueId(rs.getLong("boutique_id"));
        sc.setNomBoutique(rs.getString("nom_boutique"));
        sc.setStatut(StatutCommande.valueOf(rs.getString("statut")));
        sc.setSousTotal(rs.getBigDecimal("sous_total"));
        sc.setCommissionTotale(rs.getBigDecimal("commission_totale"));
        sc.setNetVendeur(rs.getBigDecimal("net_vendeur"));
        sc.setDateCreation(rs.getTimestamp("date_creation").toLocalDateTime());
        return sc;
    }
}
