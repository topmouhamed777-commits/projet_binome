package sn.isep.marketplace.dao;

import sn.isep.marketplace.modele.Produit;

import java.util.List;
import java.util.Optional;

public interface ProduitDao {
    Produit creer(Produit produit);
    Optional<Produit> trouverParId(Long id);
    List<Produit> lister(int limit, int offset);
}
