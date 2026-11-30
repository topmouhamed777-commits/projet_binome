package sn.isep.marketplace.dao;

import sn.isep.marketplace.modele.PanierItem;

import java.sql.Connection;
import java.util.List;
import java.util.Optional;

public interface PanierDao {
    void ajouterOuMettreAJour(Long clientId, Long offreId, int quantite);
    Optional<PanierItem> trouverItem(Long clientId, Long offreId);
    List<PanierItem> listerParClient(Long clientId);
    void supprimerItem(Long clientId, Long offreId);
    void viderPanier(Connection conn, Long clientId);
}
