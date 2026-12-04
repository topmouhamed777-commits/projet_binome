package sn.isep.marketplace.service;

import sn.isep.marketplace.dao.AvisDao;
import sn.isep.marketplace.dao.BoutiqueDao;
import sn.isep.marketplace.dao.CommandeDao;
import sn.isep.marketplace.dao.ExpeditionDao;
import sn.isep.marketplace.dao.jdbc.AvisDaoJdbc;
import sn.isep.marketplace.dao.jdbc.BoutiqueDaoJdbc;
import sn.isep.marketplace.dao.jdbc.CommandeDaoJdbc;
import sn.isep.marketplace.dao.jdbc.ExpeditionDaoJdbc;
import sn.isep.marketplace.exception.AccesRefuseException;
import sn.isep.marketplace.exception.RessourceIntrouvableException;
import sn.isep.marketplace.exception.TransitionStatutException;
import sn.isep.marketplace.exception.ValidationException;
import sn.isep.marketplace.modele.*;
import sn.isep.marketplace.util.ConnectionPool;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public class LivraisonService {
    private final ExpeditionDao expeditionDao;
    private final CommandeDao commandeDao;
    private final BoutiqueDao boutiqueDao;
    private final AvisDao avisDao;
    private final TransporteurService transporteurService;
    private final CommandeService commandeService;

    public LivraisonService() {
        this(new ExpeditionDaoJdbc(), new CommandeDaoJdbc(), new BoutiqueDaoJdbc(),
                new AvisDaoJdbc(), new TransporteurSimule(), new CommandeService());
    }

    public LivraisonService(ExpeditionDao expeditionDao, CommandeDao commandeDao, BoutiqueDao boutiqueDao,
                            AvisDao avisDao, TransporteurService transporteurService, CommandeService commandeService) {
        this.expeditionDao = expeditionDao;
        this.commandeDao = commandeDao;
        this.boutiqueDao = boutiqueDao;
        this.avisDao = avisDao;
        this.transporteurService = transporteurService;
        this.commandeService = commandeService;
    }

    public Expedition creerExpedition(Utilisateur vendeur, Long sousCommandeId, String transporteur) {
        if (vendeur == null || vendeur.getRole() != Role.VENDEUR) {
            throw new AccesRefuseException("Action reservee aux vendeurs.");
        }
        Boutique b = boutiqueDao.trouverParVendeurId(vendeur.getId())
                .orElseThrow(() -> new RessourceIntrouvableException("Boutique introuvable."));
        SousCommande sc = commandeDao.trouverSousCommandeParId(sousCommandeId)
                .orElseThrow(() -> new RessourceIntrouvableException("Sous-commande introuvable."));
        if (!sc.getBoutiqueId().equals(b.getId())) {
            throw new AccesRefuseException("Cette sous-commande ne vous appartient pas.");
        }
        if (sc.getStatut() != StatutCommande.PAYEE && sc.getStatut() != StatutCommande.EN_PREPARATION) {
            throw new TransitionStatutException("Expedition impossible au statut " + sc.getStatut());
        }
        if (transporteur == null || transporteur.isBlank()) {
            throw new ValidationException("Le nom du transporteur est obligatoire.");
        }

        if (sc.getStatut() == StatutCommande.PAYEE) {
            commandeService.transitionnerSousCommande(vendeur, sousCommandeId, StatutCommande.EN_PREPARATION);
        }

        String numeroSuivi = transporteurService.genererNumeroSuivi(transporteur, sousCommandeId);
        Connection conn = null;
        try {
            conn = ConnectionPool.getInstance().getConnection();
            conn.setAutoCommit(false);
            try {
                Expedition exp = new Expedition();
                exp.setSousCommandeId(sousCommandeId);
                exp.setTransporteur(transporteur.trim());
                exp.setNumeroSuivi(numeroSuivi);
                exp.setDateCreation(LocalDateTime.now());
                exp = expeditionDao.creer(conn, exp);

                for (EvenementSuivi ev : transporteurService.simulerProgression(exp.getId(), 1)) {
                    expeditionDao.ajouterEvenement(conn, ev);
                    exp.getEvenements().add(ev);
                }
                for (EvenementSuivi ev : transporteurService.simulerProgression(exp.getId(), 2)) {
                    expeditionDao.ajouterEvenement(conn, ev);
                    exp.getEvenements().add(ev);
                }
                conn.commit();
                commandeService.transitionnerSousCommande(vendeur, sousCommandeId, StatutCommande.EXPEDIEE);
                return exp;
            } catch (Exception ex) {
                conn.rollback();
                throw ex;
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Erreur creation expedition : " + e.getMessage(), e);
        } finally {
            ConnectionPool.getInstance().releaseConnection(conn);
        }
    }

    public void simulerEtapeSuivi(Utilisateur vendeur, Long expeditionId, Long sousCommandeId, int etape) {
        Connection conn = null;
        try {
            conn = ConnectionPool.getInstance().getConnection();
            conn.setAutoCommit(false);
            try {
                List<EvenementSuivi> evts = transporteurService.simulerProgression(expeditionId, etape);
                for (EvenementSuivi ev : evts) {
                    expeditionDao.ajouterEvenement(conn, ev);
                }
                conn.commit();
            } catch (Exception ex) {
                conn.rollback();
                throw ex;
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Erreur suivi : " + e.getMessage(), e);
        } finally {
            ConnectionPool.getInstance().releaseConnection(conn);
        }
        if (etape == 4 && vendeur != null) {
            commandeService.transitionnerSousCommande(vendeur, sousCommandeId, StatutCommande.LIVREE);
        }
    }

    public Optional<Expedition> suivreParSousCommande(Long sousCommandeId) {
        return expeditionDao.trouverParSousCommande(sousCommandeId);
    }

    public Optional<Expedition> suivreParNumero(String numeroSuivi) {
        return expeditionDao.trouverParNumeroSuivi(numeroSuivi);
    }

    public Avis laisserAvis(Long clientId, Long commandeId, Long sousCommandeId, Long ligneCommandeId, Long offreId, int note, String commentaire) {
        if (note < 1 || note > 5) {
            throw new ValidationException("La note doit etre comprise entre 1 et 5.");
        }
        Commande cmd = commandeDao.trouverParId(commandeId)
                .orElseThrow(() -> new RessourceIntrouvableException("Commande introuvable."));
        if (!cmd.getClientId().equals(clientId)) {
            throw new AccesRefuseException("Cette commande ne vous appartient pas.");
        }
        SousCommande sc = cmd.getSousCommandes().stream()
                .filter(s -> s.getId().equals(sousCommandeId))
                .findFirst()
                .orElseThrow(() -> new RessourceIntrouvableException("Sous-commande introuvable."));
        // RG-14 : avis uniquement si sous-commande LIVREE et une seule fois par ligne
        if (sc.getStatut() != StatutCommande.LIVREE) {
            throw new TransitionStatutException("Vous ne pouvez laisser un avis qu'apres livraison.");
        }
        if (avisDao.existePourLigne(ligneCommandeId)) {
            throw new ValidationException("Vous avez deja laisse un avis pour cet article.");
        }
        Avis a = new Avis();
        a.setLigneCommandeId(ligneCommandeId);
        a.setClientId(clientId);
        a.setOffreId(offreId);
        a.setNote(note);
        a.setCommentaire(commentaire != null ? commentaire.trim() : "");
        a.setDateAvis(LocalDateTime.now());
        return avisDao.creer(a);
    }

    public List<Avis> listerAvisOffre(Long offreId) {
        return avisDao.listerParOffre(offreId, 50, 0);
    }
}
