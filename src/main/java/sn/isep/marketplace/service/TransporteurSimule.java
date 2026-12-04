package sn.isep.marketplace.service;

import sn.isep.marketplace.modele.EvenementSuivi;
import sn.isep.marketplace.modele.StatutLivraison;

import java.util.List;
import java.util.UUID;

public class TransporteurSimule implements TransporteurService {

    @Override
    public String genererNumeroSuivi(String transporteur, Long sousCommandeId) {
        String prefix = (transporteur == null || transporteur.isBlank()) ? "TRK"
                : transporteur.trim().substring(0, Math.min(3, transporteur.trim().length())).toUpperCase();
        return prefix + "-" + sousCommandeId + "-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase();
    }

    @Override
    public List<EvenementSuivi> simulerProgression(Long expeditionId, int etape) {
        return switch (etape) {
            case 1 -> List.of(new EvenementSuivi(expeditionId, StatutLivraison.PREPAREE, "Colis prepare et etiquette generee"));
            case 2 -> List.of(new EvenementSuivi(expeditionId, StatutLivraison.EXPEDIEE, "Colis remis au transporteur"));
            case 3 -> List.of(new EvenementSuivi(expeditionId, StatutLivraison.EN_TRANSIT, "Colis en cours d'acheminement vers le centre de distribution"));
            case 4 -> List.of(new EvenementSuivi(expeditionId, StatutLivraison.LIVREE, "Colis livre au destinataire"));
            default -> List.of(new EvenementSuivi(expeditionId, StatutLivraison.ECHEC, "Tentative de livraison echouee"));
        };
    }
}
