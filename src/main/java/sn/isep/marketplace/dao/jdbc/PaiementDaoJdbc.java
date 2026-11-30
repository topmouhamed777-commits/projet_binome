package sn.isep.marketplace.dao.jdbc;

import sn.isep.marketplace.dao.PaiementDao;
import sn.isep.marketplace.modele.Paiement;
import sn.isep.marketplace.modele.StatutPaiement;
import sn.isep.marketplace.util.ConnectionPool;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class PaiementDaoJdbc implements PaiementDao {

    @Override
    public Paiement creer(Connection conn, Paiement p) {
        String sql = "INSERT INTO paiement (commande_id, transaction_id, montant, statut, passerelle, date_paiement) VALUES (?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, p.getCommandeId());
            ps.setString(2, p.getTransactionId());
            ps.setBigDecimal(3, p.getMontant());
            ps.setString(4, p.getStatut().name());
            ps.setString(5, p.getPasserelle());
            ps.setTimestamp(6, Timestamp.valueOf(p.getDatePaiement()));
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) {
                    p.setId(rs.getLong(1));
                }
            }
            return p;
        } catch (SQLException e) {
            throw new IllegalStateException("Erreur enregistrement paiement : " + e.getMessage(), e);
        }
    }

    @Override
    public Optional<Paiement> trouverParTransactionId(Connection conn, String transactionId) {
        String sql = "SELECT id, commande_id, transaction_id, montant, statut, passerelle, date_paiement FROM paiement WHERE transaction_id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, transactionId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapper(rs));
                }
            }
            return Optional.empty();
        } catch (SQLException e) {
            throw new IllegalStateException("Erreur lecture paiement : " + e.getMessage(), e);
        }
    }

    @Override
    public Optional<Paiement> trouverSuccesParCommande(Connection conn, Long commandeId) {
        String sql = "SELECT id, commande_id, transaction_id, montant, statut, passerelle, date_paiement FROM paiement WHERE commande_id = ? AND statut = 'SUCCES' LIMIT 1";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, commandeId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapper(rs));
                }
            }
            return Optional.empty();
        } catch (SQLException e) {
            throw new IllegalStateException("Erreur lecture paiement commande : " + e.getMessage(), e);
        }
    }

    @Override
    public List<Paiement> listerParCommande(Long commandeId) {
        String sql = "SELECT id, commande_id, transaction_id, montant, statut, passerelle, date_paiement FROM paiement WHERE commande_id = ? ORDER BY date_paiement DESC";
        List<Paiement> liste = new ArrayList<>();
        Connection conn = null;
        try {
            conn = ConnectionPool.getInstance().getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setLong(1, commandeId);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        liste.add(mapper(rs));
                    }
                }
            }
            return liste;
        } catch (SQLException e) {
            throw new IllegalStateException("Erreur liste paiements : " + e.getMessage(), e);
        } finally {
            ConnectionPool.getInstance().releaseConnection(conn);
        }
    }

    @Override
    public void mettreAJourStatut(Connection conn, Long paiementId, StatutPaiement statut) {
        String sql = "UPDATE paiement SET statut = ? WHERE id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, statut.name());
            ps.setLong(2, paiementId);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new IllegalStateException("Erreur maj statut paiement : " + e.getMessage(), e);
        }
    }

    private Paiement mapper(ResultSet rs) throws SQLException {
        Paiement p = new Paiement();
        p.setId(rs.getLong("id"));
        p.setCommandeId(rs.getLong("commande_id"));
        p.setTransactionId(rs.getString("transaction_id"));
        p.setMontant(rs.getBigDecimal("montant"));
        p.setStatut(StatutPaiement.valueOf(rs.getString("statut")));
        p.setPasserelle(rs.getString("passerelle"));
        p.setDatePaiement(rs.getTimestamp("date_paiement").toLocalDateTime());
        return p;
    }
}
