package sn.isep.marketplace.service;

import sn.isep.marketplace.dao.*;
import sn.isep.marketplace.dao.jdbc.*;
import sn.isep.marketplace.exception.*;
import sn.isep.marketplace.modele.*;
import sn.isep.marketplace.util.ConfigManager;
import sn.isep.marketplace.util.ConnectionPool;
import sn.isep.marketplace.util.JournalUtil;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

public class CommandeService {
    private final PanierDao panierDao;
    private final OffreDao offreDao;
    private final ProduitDao produitDao;
    private final BoutiqueDao boutiqueDao;
    private final CategorieDao categorieDao;
    private final CommandeDao commandeDao;
    private final PaiementDao paiementDao;
    private final MouvementStockDao mouvementStockDao;
    private final PasserellePaiement passerellePaiement;

    public CommandeService() {
        this(new PanierDaoJdbc(), new OffreDaoJdbc(), new ProduitDaoJdbc(), new BoutiqueDaoJdbc(),
                new CategorieDaoJdbc(), new CommandeDaoJdbc(), new PaiementDaoJdbc(),
                new MouvementStockDaoJdbc(), new PasserellePaiementSimulee());
    }

    public CommandeService(PanierDao panierDao, OffreDao offreDao, ProduitDao produitDao,
                           BoutiqueDao boutiqueDao, CategorieDao categorieDao, CommandeDao commandeDao,
                           PaiementDao paiementDao, MouvementStockDao mouvementStockDao,
                           PasserellePaiement passerellePaiement) {
        this.panierDao = panierDao;
        this.offreDao = offreDao;
        this.produitDao = produitDao;
        this.boutiqueDao = boutiqueDao;
        this.categorieDao = categorieDao;
        this.commandeDao = commandeDao;
        this.paiementDao = paiementDao;
        this.mouvementStockDao = mouvementStockDao;
        this.passerellePaiement = passerellePaiement;
    }

    public Commande validerPanier(Long clientId, String adresseLivraison) {
        if (adresseLivraison == null || adresseLivraison.isBlank()) {
            throw new ValidationException("L'adresse de livraison est obligatoire.");
        }
        List<PanierItem> items = panierDao.listerParClient(clientId);
        if (items.isEmpty()) {
            throw new ValidationException("Votre panier est vide.");
        }

        BigDecimal tauxDefaut = ConfigManager.getBigDecimal("commission.default.rate", "10.00");
        Connection conn = null;
        try {
            conn = ConnectionPool.getInstance().getConnection();
            conn.setAutoCommit(false);
            try {
                // Regrouper les lignes par boutique (EF-17)
                Map<Long, List<LigneCommande>> lignesParBoutique = new LinkedHashMap<>();
                BigDecimal totalCommande = BigDecimal.ZERO;

                for (PanierItem item : items) {
                    Offre offre = offreDao.trouverParIdPourMiseAJour(conn, item.getOffreId())
                            .orElseThrow(() -> new RessourceIntrouvableException("Offre introuvable #" + item.getOffreId()));
                    if (!offre.isActive()) {
                        throw new ValidationException("Une offre du panier n'est plus active.");
                    }
                    if (offre.getStockDisponible() < item.getQuantite()) {
                        throw new StockInsuffisantException("Stock insuffisant pour l'offre #" + offre.getId()
                                + " (disponible : " + offre.getStockDisponible() + ").");
                    }
                    // RG-07 : verrouillage optimiste en plus du FOR UPDATE
                    boolean ok = offreDao.mettreAJourStockOptimiste(
                            conn, offre.getId(), offre.getStockPhysique(),
                            offre.getStockReserve() + item.getQuantite(), offre.getVersion());
                    if (!ok) {
                        throw new ConflitConcurrenceException("Conflit de concurrence sur le stock de l'offre #" + offre.getId());
                    }
                    mouvementStockDao.enregistrer(conn, new MouvementStock(
                            offre.getId(), TypeMouvement.RESERVATION, item.getQuantite(), "Reservation commande client #" + clientId));

                    Produit produit = produitDao.trouverParId(offre.getProduitId())
                            .orElseThrow(() -> new RessourceIntrouvableException("Produit introuvable."));
                    Boutique boutique = boutiqueDao.trouverParId(offre.getBoutiqueId())
                            .orElseThrow(() -> new RessourceIntrouvableException("Boutique introuvable."));
                    Categorie categorie = categorieDao.trouverParId(produit.getCategorieId()).orElse(null);

                    BigDecimal taux = determinerTauxCommission(boutique, categorie, tauxDefaut);

                    LigneCommande lc = new LigneCommande();
                    lc.setOffreId(offre.getId());
                    lc.setNomProduitSnapshot(produit.getNom());
                    lc.setPrixUnitaire(offre.getPrix()); // RG-05 : prix fige
                    lc.setQuantite(item.getQuantite());
                    lc.calculerMontants(taux); // RG-09

                    totalCommande = totalCommande.add(lc.getSousTotal());
                    lignesParBoutique.computeIfAbsent(boutique.getId(), k -> new ArrayList<>()).add(lc);
                }

                LocalDateTime now = LocalDateTime.now();
                Commande cmd = new Commande();
                cmd.setReference("CMD-" + System.currentTimeMillis() + "-" + clientId);
                cmd.setClientId(clientId);
                cmd.setAdresseLivraison(adresseLivraison.trim());
                cmd.setStatut(StatutCommande.EN_ATTENTE);
                cmd.setMontantTotal(totalCommande);
                cmd.setDateCreation(now);
                cmd.setDateExpiration(now.plusMinutes(15)); // RG-06
                cmd = commandeDao.creerCommande(conn, cmd);

                List<LigneCommande> toutesLignes = new ArrayList<>();
                for (Map.Entry<Long, List<LigneCommande>> entry : lignesParBoutique.entrySet()) {
                    BigDecimal scTotal = BigDecimal.ZERO;
                    BigDecimal scComm = BigDecimal.ZERO;
                    BigDecimal scNet = BigDecimal.ZERO;
                    for (LigneCommande lc : entry.getValue()) {
                        scTotal = scTotal.add(lc.getSousTotal());
                        scComm = scComm.add(lc.getMontantCommission());
                        scNet = scNet.add(lc.getMontantNetVendeur());
                    }
                    SousCommande sc = new SousCommande();
                    sc.setCommandeId(cmd.getId());
                    sc.setBoutiqueId(entry.getKey());
                    sc.setStatut(StatutCommande.EN_ATTENTE);
                    sc.setSousTotal(scTotal);
                    sc.setCommissionTotale(scComm);
                    sc.setNetVendeur(scNet);
                    sc.setDateCreation(now);
                    sc = commandeDao.creerSousCommande(conn, sc);

                    for (LigneCommande lc : entry.getValue()) {
                        lc.setSousCommandeId(sc.getId());
                        toutesLignes.add(lc);
                    }
                    sc.setLignes(entry.getValue());
                    cmd.getSousCommandes().add(sc);
                }
                commandeDao.creerLignesBatch(conn, toutesLignes);
                panierDao.viderPanier(conn, clientId);

                conn.commit();
                JournalUtil.logNotification("client#" + clientId, "Commande creee", cmd.getReference());
                return cmd;
            } catch (Exception ex) {
                conn.rollback();
                throw ex;
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Erreur validation panier : " + e.getMessage(), e);
        } finally {
            ConnectionPool.getInstance().releaseConnection(conn);
        }
    }

    public BigDecimal determinerTauxCommission(Boutique boutique, Categorie categorie, BigDecimal tauxDefaut) {
        // RG-08 : taux vendeur > taux categorie > taux defaut (10%)
        if (boutique != null && boutique.getTauxCommission() != null) {
            return boutique.getTauxCommission();
        }
        if (categorie != null && categorie.getTauxCommission() != null) {
            return categorie.getTauxCommission();
        }
        return tauxDefaut;
    }

    public Paiement payerCommande(Long commandeId, String modeTestCarte) {
        Commande cmd = commandeDao.trouverParId(commandeId)
                .orElseThrow(() -> new RessourceIntrouvableException("Commande introuvable."));
        if (cmd.getStatut() != StatutCommande.EN_ATTENTE) {
            throw new TransitionStatutException("Cette commande n'est plus en attente de paiement (statut : " + cmd.getStatut() + ").");
        }
        PasserellePaiement.ResultatPaiement res = passerellePaiement.payer(cmd.getReference(), cmd.getMontantTotal(), modeTestCarte);
        if (!res.succes()) {
            throw new ValidationException("Echec du paiement : " + res.message());
        }
        return confirmerPaiement(commandeId, res.transactionId(), passerellePaiement.getNomPasserelle());
    }

    public Paiement confirmerPaiement(Long commandeId, String transactionId, String nomPasserelle) {
        if (transactionId == null || transactionId.isBlank()) {
            throw new ValidationException("Identifiant de transaction requis.");
        }
        Connection conn = null;
        try {
            conn = ConnectionPool.getInstance().getConnection();
            conn.setAutoCommit(false);
            try {
                // RG-10 : idempotence sur transaction_id
                Optional<Paiement> existant = paiementDao.trouverParTransactionId(conn, transactionId);
                if (existant.isPresent()) {
                    conn.commit();
                    return existant.get();
                }

                Commande cmd = commandeDao.trouverParId(conn, commandeId)
                        .orElseThrow(() -> new RessourceIntrouvableException("Commande introuvable."));
                if (cmd.getStatut() == StatutCommande.EXPIREE || cmd.getStatut() == StatutCommande.ANNULEE) {
                    throw new TransitionStatutException("Commande " + cmd.getStatut() + ", paiement impossible.");
                }
                if (cmd.getStatut() == StatutCommande.PAYEE) {
                    conn.commit();
                    return paiementDao.trouverSuccesParCommande(conn, commandeId).orElse(null);
                }

                Paiement p = new Paiement();
                p.setCommandeId(commandeId);
                p.setTransactionId(transactionId);
                p.setMontant(cmd.getMontantTotal());
                p.setStatut(StatutPaiement.SUCCES);
                p.setPasserelle(nomPasserelle != null ? nomPasserelle : "PasserelleTest");
                p.setDatePaiement(LocalDateTime.now());
                p = paiementDao.creer(conn, p);

                commandeDao.mettreAJourStatutCommande(conn, commandeId, StatutCommande.PAYEE);
                for (SousCommande sc : cmd.getSousCommandes()) {
                    commandeDao.mettreAJourStatutSousCommande(conn, sc.getId(), StatutCommande.PAYEE);
                    for (LigneCommande lc : sc.getLignes()) {
                        Offre offre = offreDao.trouverParIdPourMiseAJour(conn, lc.getOffreId())
                                .orElseThrow(() -> new RessourceIntrouvableException("Offre introuvable."));
                        int newPhys = offre.getStockPhysique() - lc.getQuantite();
                        int newRes = Math.max(0, offre.getStockReserve() - lc.getQuantite());
                        boolean ok = offreDao.mettreAJourStockOptimiste(conn, offre.getId(), newPhys, newRes, offre.getVersion());
                        if (!ok) {
                            throw new StockInsuffisantException("Impossible de decrementer le stock de l'offre #" + offre.getId());
                        }
                        mouvementStockDao.enregistrer(conn, new MouvementStock(
                                offre.getId(), TypeMouvement.SORTIE, lc.getQuantite(), "Paiement commande " + cmd.getReference()));
                        if ((newPhys - newRes) <= offre.getSeuilAlerte()) {
                            JournalUtil.logAlerteStock("Offre #" + offre.getId() + " sous le seuil apres vente (dispo=" + (newPhys - newRes) + ")");
                        }
                    }
                }
                conn.commit();
                JournalUtil.logNotification("client#" + cmd.getClientId(), "Paiement confirme", "Transaction " + transactionId);
                return p;
            } catch (Exception ex) {
                conn.rollback();
                throw ex;
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Erreur confirmation paiement : " + e.getMessage(), e);
        } finally {
            ConnectionPool.getInstance().releaseConnection(conn);
        }
    }

    public int expirerCommandesNonPayees(LocalDateTime referenceTemps) {
        Connection conn = null;
        try {
            conn = ConnectionPool.getInstance().getConnection();
            conn.setAutoCommit(false);
            try {
                List<Commande> expirees = commandeDao.listerCommandesExpirees(conn, referenceTemps);
                for (Commande cmd : expirees) {
                    commandeDao.mettreAJourStatutCommande(conn, cmd.getId(), StatutCommande.EXPIREE);
                    for (SousCommande sc : cmd.getSousCommandes()) {
                        commandeDao.mettreAJourStatutSousCommande(conn, sc.getId(), StatutCommande.EXPIREE);
                        for (LigneCommande lc : sc.getLignes()) {
                            Offre offre = offreDao.trouverParIdPourMiseAJour(conn, lc.getOffreId()).orElse(null);
                            if (offre != null) {
                                int newRes = Math.max(0, offre.getStockReserve() - lc.getQuantite());
                                offreDao.mettreAJourStockOptimiste(conn, offre.getId(), offre.getStockPhysique(), newRes, offre.getVersion());
                                mouvementStockDao.enregistrer(conn, new MouvementStock(
                                        offre.getId(), TypeMouvement.LIBERATION, lc.getQuantite(), "Expiration commande " + cmd.getReference()));
                            }
                        }
                    }
                }
                conn.commit();
                return expirees.size();
            } catch (Exception ex) {
                conn.rollback();
                throw ex;
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Erreur expiration commandes : " + e.getMessage(), e);
        } finally {
            ConnectionPool.getInstance().releaseConnection(conn);
        }
    }

    public void annulerCommande(Long clientId, Long commandeId) {
        Connection conn = null;
        try {
            conn = ConnectionPool.getInstance().getConnection();
            conn.setAutoCommit(false);
            try {
                Commande cmd = commandeDao.trouverParId(conn, commandeId)
                        .orElseThrow(() -> new RessourceIntrouvableException("Commande introuvable."));
                if (!cmd.getClientId().equals(clientId)) {
                    throw new AccesRefuseException("Vous ne pouvez annuler que vos propres commandes.");
                }
                if (cmd.getStatut() == StatutCommande.ANNULEE || cmd.getStatut() == StatutCommande.EXPIREE) {
                    throw new TransitionStatutException("Commande deja " + cmd.getStatut());
                }
                // RG-11 : aucune sous-commande ne doit etre EXPEDIEE ou LIVREE
                for (SousCommande sc : cmd.getSousCommandes()) {
                    if (sc.getStatut() == StatutCommande.EXPEDIEE || sc.getStatut() == StatutCommande.LIVREE) {
                        throw new TransitionStatutException("Annulation impossible : une sous-commande est deja " + sc.getStatut());
                    }
                }

                boolean etaitPayee = cmd.getStatut() != StatutCommande.EN_ATTENTE;
                if (etaitPayee) {
                    Optional<Paiement> pOpt = paiementDao.trouverSuccesParCommande(conn, commandeId);
                    if (pOpt.isPresent()) {
                        Paiement p = pOpt.get();
                        passerellePaiement.rembourser(p.getTransactionId(), p.getMontant());
                        paiementDao.mettreAJourStatut(conn, p.getId(), StatutPaiement.REMBOURSE);
                    }
                }

                commandeDao.mettreAJourStatutCommande(conn, commandeId, StatutCommande.ANNULEE);
                for (SousCommande sc : cmd.getSousCommandes()) {
                    commandeDao.mettreAJourStatutSousCommande(conn, sc.getId(), StatutCommande.ANNULEE);
                    for (LigneCommande lc : sc.getLignes()) {
                        Offre offre = offreDao.trouverParIdPourMiseAJour(conn, lc.getOffreId()).orElse(null);
                        if (offre != null) {
                            if (etaitPayee) {
                                offreDao.mettreAJourStockOptimiste(conn, offre.getId(),
                                        offre.getStockPhysique() + lc.getQuantite(), offre.getStockReserve(), offre.getVersion());
                                mouvementStockDao.enregistrer(conn, new MouvementStock(
                                        offre.getId(), TypeMouvement.ENTREE, lc.getQuantite(), "Retour annulation " + cmd.getReference()));
                            } else {
                                int newRes = Math.max(0, offre.getStockReserve() - lc.getQuantite());
                                offreDao.mettreAJourStockOptimiste(conn, offre.getId(),
                                        offre.getStockPhysique(), newRes, offre.getVersion());
                                mouvementStockDao.enregistrer(conn, new MouvementStock(
                                        offre.getId(), TypeMouvement.LIBERATION, lc.getQuantite(), "Annulation " + cmd.getReference()));
                            }
                        }
                    }
                }
                conn.commit();
                JournalUtil.logNotification("client#" + clientId, "Commande annulee", cmd.getReference());
            } catch (Exception ex) {
                conn.rollback();
                throw ex;
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Erreur annulation commande : " + e.getMessage(), e);
        } finally {
            ConnectionPool.getInstance().releaseConnection(conn);
        }
    }

    public void transitionnerSousCommande(Utilisateur vendeur, Long scId, StatutCommande nouveauStatut) {
        if (vendeur == null || vendeur.getRole() != Role.VENDEUR) {
            throw new AccesRefuseException("Action reservee aux vendeurs.");
        }
        Boutique b = boutiqueDao.trouverParVendeurId(vendeur.getId())
                .orElseThrow(() -> new RessourceIntrouvableException("Boutique introuvable."));

        Connection conn = null;
        try {
            conn = ConnectionPool.getInstance().getConnection();
            conn.setAutoCommit(false);
            try {
                SousCommande sc = commandeDao.trouverSousCommandeParId(conn, scId)
                        .orElseThrow(() -> new RessourceIntrouvableException("Sous-commande introuvable."));
                if (!sc.getBoutiqueId().equals(b.getId())) {
                    throw new AccesRefuseException("Cette sous-commande ne vous appartient pas.");
                }
                verifierTransitionSousCommande(sc.getStatut(), nouveauStatut);
                commandeDao.mettreAJourStatutSousCommande(conn, scId, nouveauStatut);

                // RG-12 : recalculer le statut de la commande parente
                List<SousCommande> soeurs = commandeDao.listerSousCommandesParCommande(conn, sc.getCommandeId());
                StatutCommande statutParent = calculerStatutCommandeParent(soeurs);
                if (statutParent != null) {
                    commandeDao.mettreAJourStatutCommande(conn, sc.getCommandeId(), statutParent);
                }
                conn.commit();
            } catch (Exception ex) {
                conn.rollback();
                throw ex;
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Erreur transition sous-commande : " + e.getMessage(), e);
        } finally {
            ConnectionPool.getInstance().releaseConnection(conn);
        }
    }

    public void verifierTransitionSousCommande(StatutCommande actuel, StatutCommande cible) {
        // RG-13 : EN_ATTENTE -> PAYEE -> EN_PREPARATION -> EXPEDIEE -> LIVREE
        boolean valide = switch (actuel) {
            case EN_ATTENTE -> cible == StatutCommande.PAYEE;
            case PAYEE -> cible == StatutCommande.EN_PREPARATION;
            case EN_PREPARATION -> cible == StatutCommande.EXPEDIEE;
            case EXPEDIEE -> cible == StatutCommande.LIVREE;
            default -> false;
        };
        if (!valide) {
            throw new TransitionStatutException("Transition interdite : " + actuel + " -> " + cible);
        }
    }

    private StatutCommande calculerStatutCommandeParent(List<SousCommande> soeurs) {
        if (soeurs.isEmpty()) return null;
        boolean toutesLivrees = soeurs.stream().allMatch(s -> s.getStatut() == StatutCommande.LIVREE);
        if (toutesLivrees) return StatutCommande.LIVREE;
        boolean toutesExpedieesOuLivrees = soeurs.stream().allMatch(s -> s.getStatut() == StatutCommande.EXPEDIEE || s.getStatut() == StatutCommande.LIVREE);
        if (toutesExpedieesOuLivrees) return StatutCommande.EXPEDIEE;
        boolean uneEnPrep = soeurs.stream().anyMatch(s -> s.getStatut() == StatutCommande.EN_PREPARATION);
        if (uneEnPrep) return StatutCommande.EN_PREPARATION;
        return null;
    }

    public List<Commande> listerCommandesClient(Long clientId, int limit, int offset) {
        return commandeDao.listerParClient(clientId, limit, offset);
    }

    public List<SousCommande> listerSousCommandesVendeur(Utilisateur vendeur, int limit, int offset) {
        Boutique b = boutiqueDao.trouverParVendeurId(vendeur.getId())
                .orElseThrow(() -> new RessourceIntrouvableException("Boutique introuvable."));
        return commandeDao.listerSousCommandesParBoutique(b.getId(), limit, offset);
    }

    public ReleveVendeur genererReleveVendeur(Utilisateur vendeur, LocalDate debut, LocalDate fin) {
        Boutique b = boutiqueDao.trouverParVendeurId(vendeur.getId())
                .orElseThrow(() -> new RessourceIntrouvableException("Boutique introuvable."));
        List<SousCommande> scs = commandeDao.listerSousCommandesBoutiquePeriode(
                b.getId(), debut.atStartOfDay(), fin.atTime(23, 59, 59));
        ReleveVendeur releve = new ReleveVendeur();
        releve.setBoutique(b);
        releve.setDebut(debut);
        releve.setFin(fin);
        releve.setSousCommandes(scs);
        BigDecimal brut = BigDecimal.ZERO;
        BigDecimal comm = BigDecimal.ZERO;
        BigDecimal net = BigDecimal.ZERO;
        for (SousCommande sc : scs) {
            brut = brut.add(sc.getSousTotal());
            comm = comm.add(sc.getCommissionTotale());
            net = net.add(sc.getNetVendeur());
        }
        releve.setChiffreAffairesBrut(brut);
        releve.setCommissions(comm);
        releve.setMontantNetAReverser(net);
        return releve;
    }

    public Optional<Commande> trouverCommandeParId(Long id) {
        return commandeDao.trouverParId(id);
    }
}
