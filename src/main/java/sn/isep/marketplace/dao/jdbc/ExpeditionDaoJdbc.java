package sn.isep.marketplace.dao.jdbc;

import sn.isep.marketplace.dao.ExpeditionDao;
import sn.isep.marketplace.modele.EvenementSuivi;
import sn.isep.marketplace.modele.Expedition;
import sn.isep.marketplace.modele.StatutLivraison;
import sn.isep.marketplace.util.ConnectionPool;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class ExpeditionDaoJdbc implements ExpeditionDao {

    @Override
    public Expedition creer(Connection conn, Expedition e) {
        String sql = "INSERT INTO expedition (sous_commande_id, transporteur, numero_suivi, date_creation) VALUES (?, ?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, e.getSousCommandeId());
            ps.setString(2, e.getTransporteur());
            ps.setString(3, e.getNumeroSuivi());
            ps.setTimestamp(4, Timestamp.valueOf(e.getDateCreation()));
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) {
                    e.setId(rs.getLong(1));
                }
            }
            return e;
        } catch (SQLException ex) {
            throw new IllegalStateException("Erreur creation expedition : " + ex.getMessage(), ex);
        }
    }

    @Override
    public void ajouterEvenement(Connection conn, EvenementSuivi evt) {
        String sql = "INSERT INTO evenement_suivi (expedition_id, statut, description, date_evenement) VALUES (?, ?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, evt.getExpeditionId());
            ps.setString(2, evt.getStatut().name());
            ps.setString(3, evt.getDescription());
            ps.setTimestamp(4, Timestamp.valueOf(evt.getDateEvenement()));
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) {
                    evt.setId(rs.getLong(1));
                }
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Erreur ajout evenement suivi : " + ex.getMessage(), ex);
        }
    }

    @Override
    public Optional<Expedition> trouverParSousCommande(Long sousCommandeId) {
        String sql = "SELECT id, sous_commande_id, transporteur, numero_suivi, date_creation FROM expedition WHERE sous_commande_id = ?";
        Connection conn = null;
        try {
            conn = ConnectionPool.getInstance().getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setLong(1, sousCommandeId);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        Expedition e = mapper(rs);
                        e.setEvenements(listerEvenements(e.getId()));
                        return Optional.of(e);
                    }
                }
            }
            return Optional.empty();
        } catch (SQLException ex) {
            throw new IllegalStateException("Erreur lecture expedition : " + ex.getMessage(), ex);
        } finally {
            ConnectionPool.getInstance().releaseConnection(conn);
        }
    }

    @Override
    public Optional<Expedition> trouverParNumeroSuivi(String numeroSuivi) {
        String sql = "SELECT id, sous_commande_id, transporteur, numero_suivi, date_creation FROM expedition WHERE numero_suivi = ?";
        Connection conn = null;
        try {
            conn = ConnectionPool.getInstance().getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, numeroSuivi);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        Expedition e = mapper(rs);
                        e.setEvenements(listerEvenements(e.getId()));
                        return Optional.of(e);
                    }
                }
            }
            return Optional.empty();
        } catch (SQLException ex) {
            throw new IllegalStateException("Erreur recherche expedition : " + ex.getMessage(), ex);
        } finally {
            ConnectionPool.getInstance().releaseConnection(conn);
        }
    }

    @Override
    public List<EvenementSuivi> listerEvenements(Long expeditionId) {
        String sql = "SELECT id, expedition_id, statut, description, date_evenement FROM evenement_suivi WHERE expedition_id = ? ORDER BY date_evenement ASC, id ASC";
        List<EvenementSuivi> liste = new ArrayList<>();
        Connection conn = null;
        try {
            conn = ConnectionPool.getInstance().getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setLong(1, expeditionId);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        EvenementSuivi ev = new EvenementSuivi();
                        ev.setId(rs.getLong("id"));
                        ev.setExpeditionId(rs.getLong("expedition_id"));
                        ev.setStatut(StatutLivraison.valueOf(rs.getString("statut")));
                        ev.setDescription(rs.getString("description"));
                        ev.setDateEvenement(rs.getTimestamp("date_evenement").toLocalDateTime());
                        liste.add(ev);
                    }
                }
            }
            return liste;
        } catch (SQLException ex) {
            throw new IllegalStateException("Erreur liste evenements suivi : " + ex.getMessage(), ex);
        } finally {
            ConnectionPool.getInstance().releaseConnection(conn);
        }
    }

    private Expedition mapper(ResultSet rs) throws SQLException {
        Expedition e = new Expedition();
        e.setId(rs.getLong("id"));
        e.setSousCommandeId(rs.getLong("sous_commande_id"));
        e.setTransporteur(rs.getString("transporteur"));
        e.setNumeroSuivi(rs.getString("numero_suivi"));
        e.setDateCreation(rs.getTimestamp("date_creation").toLocalDateTime());
        return e;
    }
}
