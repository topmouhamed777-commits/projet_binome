package sn.isep.marketplace.dao;

import sn.isep.marketplace.modele.EvenementSuivi;
import sn.isep.marketplace.modele.Expedition;

import java.sql.Connection;
import java.util.List;
import java.util.Optional;

public interface ExpeditionDao {
    Expedition creer(Connection conn, Expedition expedition);
    void ajouterEvenement(Connection conn, EvenementSuivi evt);
    Optional<Expedition> trouverParSousCommande(Long sousCommandeId);
    Optional<Expedition> trouverParNumeroSuivi(String numeroSuivi);
    List<EvenementSuivi> listerEvenements(Long expeditionId);
}
