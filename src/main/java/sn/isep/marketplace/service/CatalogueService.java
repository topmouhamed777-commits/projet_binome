package sn.isep.marketplace.service;

import sn.isep.marketplace.dao.*;
import sn.isep.marketplace.dao.jdbc.*;
import sn.isep.marketplace.exception.AccesRefuseException;
import sn.isep.marketplace.exception.RessourceIntrouvableException;
import sn.isep.marketplace.exception.StockInsuffisantException;
import sn.isep.marketplace.exception.ValidationException;
import sn.isep.marketplace.modele.*;
import sn.isep.marketplace.util.CacheMemoire;
import sn.isep.marketplace.util.ConfigManager;
import sn.isep.marketplace.util.ConnectionPool;
import sn.isep.marketplace.util.JournalUtil;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public class CatalogueService {
    private final CategorieDao categorieDao;
    private final ProduitDao produitDao;
    private final OffreDao offreDao;
    private final BoutiqueDao boutiqueDao;
    private final MouvementStockDao mouvementStockDao;

    private final CacheMemoire<String, List<Categorie>> cacheCategories;
    private final CacheMemoire<Long, CatalogueOffreVue> cacheFiches;
    private final CacheMemoire<String, ResultatRecherche> cacheRecherche;

    public CatalogueService() {
        this(new CategorieDaoJdbc(), new ProduitDaoJdbc(), new OffreDaoJdbc(), new BoutiqueDaoJdbc(), new MouvementStockDaoJdbc());
    }

    public CatalogueService(CategorieDao categorieDao, ProduitDao produitDao, OffreDao offreDao, BoutiqueDao boutiqueDao, MouvementStockDao mouvementStockDao) {
        this.categorieDao = categorieDao;
        this.produitDao = produitDao;
        this.offreDao = offreDao;
        this.boutiqueDao = boutiqueDao;
        this.mouvementStockDao = mouvementStockDao;
        long ttl = ConfigManager.getInt("cache.ttl.seconds", 60);
        this.cacheCategories = new CacheMemoire<>(ttl);
        this.cacheFiches = new CacheMemoire<>(ttl);
        this.cacheRecherche = new CacheMemoire<>(ttl);
    }

    public Categorie creerCategorie(Utilisateur admin, String nom, Long parentId, BigDecimal tauxCommission) {
        if (admin == null || admin.getRole() != Role.ADMIN) {
            throw new AccesRefuseException("Seul l'administrateur peut gerer les categories.");
        }
        if (nom == null || nom.isBlank()) {
            throw new ValidationException("Le nom de la categorie est obligatoire.");
        }
        Categorie c = new Categorie(null, nom.trim(), parentId, tauxCommission);
        Categorie creee = categorieDao.creer(c);
        cacheCategories.clear();
        return creee;
    }

    public void definirCommissionCategorie(Utilisateur admin, Long categorieId, BigDecimal taux) {
        if (admin == null || admin.getRole() != Role.ADMIN) {
            throw new AccesRefuseException("Seul l'administrateur peut parametrer les commissions.");
        }
        categorieDao.mettreAJourTauxCommission(categorieId, taux);
        cacheCategories.clear();
    }

    public List<Categorie> listerCategories() {
        List<Categorie> cached = cacheCategories.get("ALL");
        if (cached != null) {
            return cached;
        }
        List<Categorie> liste = categorieDao.listerToutes();
        cacheCategories.put("ALL", liste);
        return liste;
    }

    public Produit creerProduit(String nom, String description, String marque, Long categorieId, String couleur, String taille, String matiere) {
        if (nom == null || nom.isBlank() || categorieId == null) {
            throw new ValidationException("Nom du produit et categorie obligatoires.");
        }
        Produit p = new Produit();
        p.setNom(nom.trim());
        p.setDescription(description != null ? description.trim() : "");
        p.setMarque(marque != null ? marque.trim() : null);
        p.setCategorieId(categorieId);
        p.setCouleur(couleur != null ? couleur.trim() : null);
        p.setTaille(taille != null ? taille.trim() : null);
        p.setMatiere(matiere != null ? matiere.trim() : null);
        p.setDateCreation(LocalDateTime.now());
        Produit cree = produitDao.creer(p);
        cacheRecherche.clear();
        return cree;
    }

    public List<Produit> listerProduits(int limit, int offset) {
        return produitDao.lister(limit, offset);
    }

    public Offre publierOffre(Utilisateur vendeur, Long produitId, BigDecimal prix, int stockInitial, int seuilAlerte, EtatProduit etat) {
        if (vendeur == null || vendeur.getRole() != Role.VENDEUR) {
            throw new AccesRefuseException("Action reservee aux vendeurs.");
        }
        Boutique boutique = boutiqueDao.trouverParVendeurId(vendeur.getId())
                .orElseThrow(() -> new RessourceIntrouvableException("Boutique introuvable pour ce vendeur."));
        // RG-01 : seule une boutique VALIDEE peut publier des offres
        if (boutique.getStatut() != StatutBoutique.VALIDEE) {
            throw new AccesRefuseException("Votre boutique doit etre VALIDEE pour publier des offres (statut actuel : " + boutique.getStatut() + ").");
        }
        if (prix == null || prix.compareTo(BigDecimal.ZERO) <= 0) {
            throw new ValidationException("Le prix doit etre strictement positif.");
        }
        if (stockInitial < 0) {
            throw new StockInsuffisantException("Le stock initial ne peut pas etre negatif.");
        }
        EtatProduit etatFinal = etat != null ? etat : EtatProduit.NEUF;
        // RG-02 : une seule offre par produit et par etat
        if (offreDao.trouverParBoutiqueProduitEtat(boutique.getId(), produitId, etatFinal).isPresent()) {
            throw new ValidationException("Vous avez deja une offre pour ce produit a l'etat " + etatFinal + ".");
        }

        Offre o = new Offre();
        o.setProduitId(produitId);
        o.setBoutiqueId(boutique.getId());
        o.setPrix(prix);
        o.setStockPhysique(stockInitial);
        o.setStockReserve(0);
        o.setSeuilAlerte(Math.max(0, seuilAlerte));
        o.setEtat(etatFinal);
        o.setActive(true);
        Offre creee = offreDao.creer(o);

        if (stockInitial > 0) {
            enregistrerMouvement(creee.getId(), TypeMouvement.ENTREE, stockInitial, "Stock initial");
        }
        verifierSeuilAlerte(creee);
        cacheRecherche.clear();
        return creee;
    }

    public void changerActivationOffre(Utilisateur vendeur, Long offreId, boolean active) {
        Offre offre = verifierProprieteOffre(vendeur, offreId);
        if (active) {
            Boutique b = boutiqueDao.trouverParId(offre.getBoutiqueId())
                    .orElseThrow(() -> new RessourceIntrouvableException("Boutique introuvable."));
            if (b.getStatut() != StatutBoutique.VALIDEE) {
                throw new AccesRefuseException("Impossible d'activer une offre tant que la boutique n'est pas VALIDEE.");
            }
        }
        offre.setActive(active);
        offreDao.mettreAJour(offre);
        invaliderCachesOffre(offreId);
    }

    public void ajusterStock(Utilisateur vendeur, Long offreId, int delta, TypeMouvement type, String commentaire) {
        verifierProprieteOffre(vendeur, offreId);
        Connection conn = null;
        try {
            conn = ConnectionPool.getInstance().getConnection();
            conn.setAutoCommit(false);
            try {
                Offre locked = offreDao.trouverParIdPourMiseAJour(conn, offreId)
                        .orElseThrow(() -> new RessourceIntrouvableException("Offre introuvable."));
                int nouveauPhysique = locked.getStockPhysique() + delta;
                if (nouveauPhysique < locked.getStockReserve() || nouveauPhysique < 0) {
                    throw new StockInsuffisantException("Le stock physique ne peut pas devenir inferieur au stock reserve (" + locked.getStockReserve() + ").");
                }
                boolean ok = offreDao.mettreAJourStockOptimiste(conn, offreId, nouveauPhysique, locked.getStockReserve(), locked.getVersion());
                if (!ok) {
                    throw new StockInsuffisantException("Echec mise a jour stock.");
                }
                mouvementStockDao.enregistrer(conn, new MouvementStock(offreId, type != null ? type : TypeMouvement.AJUSTEMENT, Math.abs(delta), commentaire));
                conn.commit();
                locked.setStockPhysique(nouveauPhysique);
                verifierSeuilAlerte(locked);
                invaliderCachesOffre(offreId);
            } catch (Exception ex) {
                conn.rollback();
                throw ex;
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Erreur ajustement stock : " + e.getMessage(), e);
        } finally {
            ConnectionPool.getInstance().releaseConnection(conn);
        }
    }

    public List<Offre> listerOffresBoutique(Utilisateur vendeur, int limit, int offset) {
        Boutique b = boutiqueDao.trouverParVendeurId(vendeur.getId())
                .orElseThrow(() -> new RessourceIntrouvableException("Boutique introuvable."));
        return offreDao.listerParBoutique(b.getId(), limit, offset);
    }

    public List<Offre> listerOffresSousSeuil(Long boutiqueId) {
        return offreDao.listerSousSeuilAlerte(boutiqueId);
    }

    public List<MouvementStock> listerMouvementsOffre(Utilisateur vendeur, Long offreId) {
        verifierProprieteOffre(vendeur, offreId);
        return mouvementStockDao.listerParOffre(offreId, 50, 0);
    }

    public ResultatRecherche rechercher(CritereRecherche critere) {
        String key = construireCleCacheRecherche(critere);
        ResultatRecherche cached = cacheRecherche.get(key);
        if (cached != null) {
            return cached;
        }
        ResultatRecherche res = offreDao.rechercherAvecFacettes(critere);
        cacheRecherche.put(key, res);
        return res;
    }

    public Optional<CatalogueOffreVue> consulterFicheOffre(Long offreId) {
        CatalogueOffreVue cached = cacheFiches.get(offreId);
        if (cached != null) {
            return Optional.of(cached);
        }
        Optional<CatalogueOffreVue> vue = offreDao.trouverVueParOffreId(offreId);
        vue.ifPresent(v -> cacheFiches.put(offreId, v));
        return vue;
    }

    public void invaliderCachesOffre(Long offreId) {
        cacheFiches.invalidate(offreId);
        cacheRecherche.clear();
    }

    private Offre verifierProprieteOffre(Utilisateur vendeur, Long offreId) {
        if (vendeur == null || vendeur.getRole() != Role.VENDEUR) {
            throw new AccesRefuseException("Action reservee aux vendeurs.");
        }
        Boutique b = boutiqueDao.trouverParVendeurId(vendeur.getId())
                .orElseThrow(() -> new RessourceIntrouvableException("Boutique introuvable."));
        Offre offre = offreDao.trouverParId(offreId)
                .orElseThrow(() -> new RessourceIntrouvableException("Offre introuvable."));
        // RG-15 : un vendeur n'accede qu'a ses propres offres
        if (!offre.getBoutiqueId().equals(b.getId())) {
            throw new AccesRefuseException("Vous ne pouvez pas modifier l'offre d'un autre vendeur.");
        }
        return offre;
    }

    private void enregistrerMouvement(Long offreId, TypeMouvement type, int qte, String comment) {
        Connection conn = null;
        try {
            conn = ConnectionPool.getInstance().getConnection();
            mouvementStockDao.enregistrer(conn, new MouvementStock(offreId, type, qte, comment));
        } catch (SQLException e) {
            throw new IllegalStateException("Erreur mouvement stock : " + e.getMessage(), e);
        } finally {
            ConnectionPool.getInstance().releaseConnection(conn);
        }
    }

    private void verifierSeuilAlerte(Offre o) {
        if (o.getStockDisponible() <= o.getSeuilAlerte()) {
            JournalUtil.logAlerteStock("Offre #" + o.getId() + " (boutique #" + o.getBoutiqueId() + ") sous le seuil : dispo=" + o.getStockDisponible() + ", seuil=" + o.getSeuilAlerte());
        }
    }

    private String construireCleCacheRecherche(CritereRecherche c) {
        return String.join("|",
                String.valueOf(c.getMotCle()),
                String.valueOf(c.getCategorieId()),
                String.valueOf(c.getPrixMin()),
                String.valueOf(c.getPrixMax()),
                String.valueOf(c.getBoutiqueId()),
                String.valueOf(c.getMarque()),
                String.valueOf(c.getCouleur()),
                String.valueOf(c.getTaille()),
                String.valueOf(c.getMatiere()),
                String.valueOf(c.isDisponibleUniquement()),
                String.valueOf(c.getNoteMin()),
                String.valueOf(c.getTri()),
                String.valueOf(c.getPage()),
                String.valueOf(c.getTaillePage())
        );
    }
}
