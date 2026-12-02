package sn.isep.marketplace.service;

import sn.isep.marketplace.dao.AdresseDao;
import sn.isep.marketplace.dao.UtilisateurDao;
import sn.isep.marketplace.dao.jdbc.AdresseDaoJdbc;
import sn.isep.marketplace.dao.jdbc.UtilisateurDaoJdbc;
import sn.isep.marketplace.exception.AccesRefuseException;
import sn.isep.marketplace.exception.ValidationException;
import sn.isep.marketplace.modele.Adresse;
import sn.isep.marketplace.modele.Role;
import sn.isep.marketplace.modele.Utilisateur;
import sn.isep.marketplace.util.MotDePasseUtil;
import sn.isep.marketplace.util.SessionContext;

import java.util.List;

public class AuthService {
    private final UtilisateurDao utilisateurDao;
    private final AdresseDao adresseDao;

    public AuthService() {
        this(new UtilisateurDaoJdbc(), new AdresseDaoJdbc());
    }

    public AuthService(UtilisateurDao utilisateurDao, AdresseDao adresseDao) {
        this.utilisateurDao = utilisateurDao;
        this.adresseDao = adresseDao;
    }

    public Utilisateur inscrire(String nom, String email, String motDePasse, String telephone, Role role) {
        if (nom == null || nom.isBlank()) {
            throw new ValidationException("Le nom est obligatoire.");
        }
        if (email == null || !email.contains("@") || !email.contains(".")) {
            throw new ValidationException("Adresse e-mail invalide.");
        }
        if (motDePasse == null || motDePasse.length() < 6) {
            throw new ValidationException("Le mot de passe doit contenir au moins 6 caracteres.");
        }
        if (utilisateurDao.trouverParEmail(email.trim().toLowerCase()).isPresent()) {
            throw new ValidationException("Un compte existe deja avec cet e-mail.");
        }
        Role roleFinal = (role == null || role == Role.ADMIN) ? Role.CLIENT : role;
        String hash = MotDePasseUtil.hacher(motDePasse);
        Utilisateur u = new Utilisateur(nom.trim(), email.trim().toLowerCase(), hash, telephone, roleFinal);
        return utilisateurDao.creer(u);
    }

    public Utilisateur connecter(String email, String motDePasse) {
        if (email == null || email.isBlank() || motDePasse == null || motDePasse.isBlank()) {
            throw new ValidationException("E-mail et mot de passe requis.");
        }
        Utilisateur u = utilisateurDao.trouverParEmail(email.trim().toLowerCase())
                .orElseThrow(() -> new AccesRefuseException("Identifiants incorrects."));
        if (!MotDePasseUtil.verifier(motDePasse, u.getMotDePasseHash())) {
            throw new AccesRefuseException("Identifiants incorrects.");
        }
        SessionContext.setUtilisateurConnecte(u);
        return u;
    }

    public void deconnecter() {
        SessionContext.deconnecter();
    }

    public Adresse ajouterAdresse(Long utilisateurId, String libelle, String rue, String ville, String telephone, boolean estDefaut) {
        if (libelle == null || libelle.isBlank() || rue == null || rue.isBlank() || ville == null || ville.isBlank()) {
            throw new ValidationException("Libelle, rue et ville sont obligatoires.");
        }
        List<Adresse> existantes = adresseDao.listerParUtilisateur(utilisateurId);
        boolean defautFinal = estDefaut || existantes.isEmpty();
        Adresse a = adresseDao.creer(new Adresse(utilisateurId, libelle.trim(), rue.trim(), ville.trim(), telephone, defautFinal));
        if (defautFinal && !existantes.isEmpty()) {
            adresseDao.definirParDefaut(utilisateurId, a.getId());
        }
        return a;
    }

    public List<Adresse> listerAdresses(Long utilisateurId) {
        return adresseDao.listerParUtilisateur(utilisateurId);
    }

    public void definirAdresseParDefaut(Long utilisateurId, Long adresseId) {
        adresseDao.definirParDefaut(utilisateurId, adresseId);
    }

    public void supprimerAdresse(Long utilisateurId, Long adresseId) {
        adresseDao.supprimer(adresseId, utilisateurId);
    }
}
