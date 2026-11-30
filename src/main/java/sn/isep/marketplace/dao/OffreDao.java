package sn.isep.marketplace.dao;

import sn.isep.marketplace.modele.*;

import java.sql.Connection;
import java.util.List;
import java.util.Optional;

public interface OffreDao {
    Offre creer(Offre offre);
    Optional<Offre> trouverParId(Long id);
    Optional<Offre> trouverParIdPourMiseAJour(Connection conn, Long id);
    Optional<Offre> trouverParBoutiqueProduitEtat(Long boutiqueId, Long produitId, EtatProduit etat);
    List<Offre> listerParBoutique(Long boutiqueId, int limit, int offset);
    List<Offre> listerSousSeuilAlerte(Long boutiqueId);
    void mettreAJour(Offre offre);
    boolean mettreAJourStockOptimiste(Connection conn, Long offreId, int nouveauStockPhysique, int nouveauStockReserve, int versionAttendue);
    void desactiverParBoutique(Connection conn, Long boutiqueId);
    ResultatRecherche rechercherAvecFacettes(CritereRecherche critere);
    List<CatalogueOffreVue> listerParCurseur(Long curseurId, int limit);
    List<CatalogueOffreVue> listerParOffset(int limit, int offset);
    Optional<CatalogueOffreVue> trouverVueParOffreId(Long offreId);
}
