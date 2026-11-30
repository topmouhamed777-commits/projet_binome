package sn.isep.marketplace.dao;

import sn.isep.marketplace.modele.Paiement;
import sn.isep.marketplace.modele.StatutPaiement;

import java.sql.Connection;
import java.util.List;
import java.util.Optional;

public interface PaiementDao {
    Paiement creer(Connection conn, Paiement paiement);
    Optional<Paiement> trouverParTransactionId(Connection conn, String transactionId);
    Optional<Paiement> trouverSuccesParCommande(Connection conn, Long commandeId);
    List<Paiement> listerParCommande(Long commandeId);
    void mettreAJourStatut(Connection conn, Long paiementId, StatutPaiement statut);
}
