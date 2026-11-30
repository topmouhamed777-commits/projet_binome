package sn.isep.marketplace.dao;

import sn.isep.marketplace.modele.MouvementStock;

import java.sql.Connection;
import java.util.List;

public interface MouvementStockDao {
    void enregistrer(Connection conn, MouvementStock mvt);
    List<MouvementStock> listerParOffre(Long offreId, int limit, int offset);
}
