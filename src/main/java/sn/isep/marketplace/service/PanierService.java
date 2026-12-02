package sn.isep.marketplace.service;

import sn.isep.marketplace.dao.OffreDao;
import sn.isep.marketplace.dao.PanierDao;
import sn.isep.marketplace.dao.jdbc.OffreDaoJdbc;
import sn.isep.marketplace.dao.jdbc.PanierDaoJdbc;
import sn.isep.marketplace.exception.RessourceIntrouvableException;
import sn.isep.marketplace.exception.StockInsuffisantException;
import sn.isep.marketplace.exception.ValidationException;
import sn.isep.marketplace.modele.Offre;
import sn.isep.marketplace.modele.PanierItem;

import java.util.List;

public class PanierService {
    private final PanierDao panierDao;
    private final OffreDao offreDao;

    public PanierService() {
        this(new PanierDaoJdbc(), new OffreDaoJdbc());
    }

    public PanierService(PanierDao panierDao, OffreDao offreDao) {
        this.panierDao = panierDao;
        this.offreDao = offreDao;
    }

    public void ajouterOuModifier(Long clientId, Long offreId, int quantite) {
        if (quantite <= 0) {
            throw new ValidationException("La quantite doit etre superieure a 0.");
        }
        Offre offre = offreDao.trouverParId(offreId)
                .orElseThrow(() -> new RessourceIntrouvableException("Offre introuvable."));
        if (!offre.isActive()) {
            throw new ValidationException("Cette offre n'est plus active.");
        }
        // RG-04 : quantite au panier <= stock disponible
        if (quantite > offre.getStockDisponible()) {
            throw new StockInsuffisantException("Stock insuffisant (disponible : " + offre.getStockDisponible() + ").");
        }
        panierDao.ajouterOuMettreAJour(clientId, offreId, quantite);
    }

    public void retirer(Long clientId, Long offreId) {
        panierDao.supprimerItem(clientId, offreId);
    }

    public List<PanierItem> listerPanier(Long clientId) {
        return panierDao.listerParClient(clientId);
    }
}
