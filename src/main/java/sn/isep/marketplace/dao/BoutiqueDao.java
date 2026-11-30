package sn.isep.marketplace.dao;

import sn.isep.marketplace.modele.Boutique;
import sn.isep.marketplace.modele.StatutBoutique;

import java.math.BigDecimal;
import java.sql.Connection;
import java.util.List;
import java.util.Optional;

public interface BoutiqueDao {
    Boutique creer(Boutique boutique);
    Optional<Boutique> trouverParId(Long id);
    Optional<Boutique> trouverParVendeurId(Long vendeurId);
    List<Boutique> listerToutes(int limit, int offset);
    List<Boutique> listerParStatut(StatutBoutique statut, int limit, int offset);
    void mettreAJourStatut(Connection conn, Long boutiqueId, StatutBoutique statut);
    void mettreAJourTauxCommission(Long boutiqueId, BigDecimal taux);
}
