package sn.isep.marketplace.dao;

import sn.isep.marketplace.modele.*;

import java.sql.Connection;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface CommandeDao {
    Commande creerCommande(Connection conn, Commande commande);
    SousCommande creerSousCommande(Connection conn, SousCommande sc);
    void creerLignesBatch(Connection conn, List<LigneCommande> lignes);

    Optional<Commande> trouverParId(Long commandeId);
    Optional<Commande> trouverParId(Connection conn, Long commandeId);
    List<Commande> listerParClient(Long clientId, int limit, int offset);
    List<Commande> listerCommandesExpirees(Connection conn, LocalDateTime maintenant);

    Optional<SousCommande> trouverSousCommandeParId(Long scId);
    Optional<SousCommande> trouverSousCommandeParId(Connection conn, Long scId);
    List<SousCommande> listerSousCommandesParCommande(Connection conn, Long commandeId);
    List<SousCommande> listerSousCommandesParBoutique(Long boutiqueId, int limit, int offset);
    List<SousCommande> listerSousCommandesBoutiquePeriode(Long boutiqueId, LocalDateTime debut, LocalDateTime fin);
    List<LigneCommande> listerLignesParSousCommande(Connection conn, Long scId);

    void mettreAJourStatutCommande(Connection conn, Long commandeId, StatutCommande statut);
    void mettreAJourStatutSousCommande(Connection conn, Long scId, StatutCommande statut);
}
