package sn.isep.marketplace.dao;

import sn.isep.marketplace.modele.Avis;

import java.util.List;

public interface AvisDao {
    Avis creer(Avis avis);
    boolean existePourLigne(Long ligneCommandeId);
    List<Avis> listerParOffre(Long offreId, int limit, int offset);
}
