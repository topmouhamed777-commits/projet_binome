package sn.isep.marketplace.dao;

import sn.isep.marketplace.modele.Categorie;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

public interface CategorieDao {
    Categorie creer(Categorie categorie);
    Optional<Categorie> trouverParId(Long id);
    List<Categorie> listerToutes();
    void mettreAJourTauxCommission(Long categorieId, BigDecimal taux);
}
