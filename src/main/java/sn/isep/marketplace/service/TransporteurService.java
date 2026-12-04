package sn.isep.marketplace.service;

import sn.isep.marketplace.modele.EvenementSuivi;

import java.util.List;

public interface TransporteurService {
    String genererNumeroSuivi(String transporteur, Long sousCommandeId);
    List<EvenementSuivi> simulerProgression(Long expeditionId, int etape);
}
