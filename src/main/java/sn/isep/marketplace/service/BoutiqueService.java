package sn.isep.marketplace.service;

import sn.isep.marketplace.dao.BoutiqueDao;
import sn.isep.marketplace.dao.OffreDao;
import sn.isep.marketplace.dao.UtilisateurDao;
import sn.isep.marketplace.dao.jdbc.BoutiqueDaoJdbc;
import sn.isep.marketplace.dao.jdbc.OffreDaoJdbc;
import sn.isep.marketplace.dao.jdbc.UtilisateurDaoJdbc;
import sn.isep.marketplace.exception.AccesRefuseException;
import sn.isep.marketplace.exception.RessourceIntrouvableException;
import sn.isep.marketplace.exception.ValidationException;
import sn.isep.marketplace.modele.Boutique;
import sn.isep.marketplace.modele.Role;
import sn.isep.marketplace.modele.StatutBoutique;
import sn.isep.marketplace.modele.Utilisateur;
import sn.isep.marketplace.util.ConnectionPool;
import sn.isep.marketplace.util.JournalUtil;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public class BoutiqueService {
    private final BoutiqueDao boutiqueDao;
    private final OffreDao offreDao;
    private final UtilisateurDao utilisateurDao;

    public BoutiqueService() {
        this(new BoutiqueDaoJdbc(), new OffreDaoJdbc(), new UtilisateurDaoJdbc());
    }

    public BoutiqueService(BoutiqueDao boutiqueDao, OffreDao offreDao, UtilisateurDao utilisateurDao) {
        this.boutiqueDao = boutiqueDao;
        this.offreDao = offreDao;
        this.utilisateurDao = utilisateurDao;
    }

    public Boutique demanderOuverture(Utilisateur utilisateur, String nom, String description, String coordonneesReversement) {
        if (utilisateur == null) {
            throw new AccesRefuseException("Connexion requise.");
        }
        if (nom == null || nom.isBlank() || coordonneesReversement == null || coordonneesReversement.isBlank()) {
            throw new ValidationException("Le nom de la boutique et les coordonnees de reversement sont obligatoires.");
        }
        if (boutiqueDao.trouverParVendeurId(utilisateur.getId()).isPresent()) {
            throw new ValidationException("Vous possedez deja une boutique.");
        }
        Boutique b = new Boutique();
        b.setVendeurId(utilisateur.getId());
        b.setNom(nom.trim());
        b.setDescription(description != null ? description.trim() : "");
        b.setCoordonneesReversement(coordonneesReversement.trim());
        b.setStatut(StatutBoutique.EN_ATTENTE);
        b.setDateCreation(LocalDateTime.now());
        Boutique creee = boutiqueDao.creer(b);
        if (utilisateur.getRole() == Role.CLIENT) {
            utilisateurDao.mettreAJourRole(utilisateur.getId(), Role.VENDEUR);
            utilisateur.setRole(Role.VENDEUR);
        }
        JournalUtil.logNotification(utilisateur.getEmail(), "Demande boutique", "Demande enregistree pour " + b.getNom());
        return creee;
    }

    public void changerStatutBoutique(Utilisateur admin, Long boutiqueId, StatutBoutique nouveauStatut) {
        verifierAdmin(admin);
        Boutique b = boutiqueDao.trouverParId(boutiqueId)
                .orElseThrow(() -> new RessourceIntrouvableException("Boutique introuvable."));

        Connection conn = null;
        try {
            conn = ConnectionPool.getInstance().getConnection();
            conn.setAutoCommit(false);
            try {
                boutiqueDao.mettreAJourStatut(conn, b.getId(), nouveauStatut);
                if (nouveauStatut == StatutBoutique.SUSPENDUE) {
                    // RG-01 : la suspension d'une boutique desactive toutes ses offres
                    offreDao.desactiverParBoutique(conn, b.getId());
                }
                conn.commit();
                JournalUtil.logNotification("boutique#" + b.getId(), "Statut boutique", "Nouveau statut : " + nouveauStatut);
            } catch (Exception ex) {
                conn.rollback();
                throw ex;
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Erreur transaction changement statut boutique : " + e.getMessage(), e);
        } finally {
            ConnectionPool.getInstance().releaseConnection(conn);
        }
    }

    public void definirTauxCommissionBoutique(Utilisateur admin, Long boutiqueId, BigDecimal taux) {
        verifierAdmin(admin);
        if (taux != null && (taux.compareTo(BigDecimal.ZERO) < 0 || taux.compareTo(BigDecimal.valueOf(100)) > 0)) {
            throw new ValidationException("Le taux de commission doit etre compris entre 0 et 100.");
        }
        boutiqueDao.mettreAJourTauxCommission(boutiqueId, taux);
    }

    public Optional<Boutique> trouverBoutiqueVendeur(Long vendeurId) {
        return boutiqueDao.trouverParVendeurId(vendeurId);
    }

    public List<Boutique> listerToutes(int limit, int offset) {
        return boutiqueDao.listerToutes(limit, offset);
    }

    public List<Boutique> listerParStatut(StatutBoutique statut, int limit, int offset) {
        return boutiqueDao.listerParStatut(statut, limit, offset);
    }

    private void verifierAdmin(Utilisateur admin) {
        if (admin == null || admin.getRole() != Role.ADMIN) {
            throw new AccesRefuseException("Action reservee a l'administrateur.");
        }
    }
}
