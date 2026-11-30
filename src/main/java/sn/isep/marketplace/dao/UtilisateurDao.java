package sn.isep.marketplace.dao;

import sn.isep.marketplace.modele.Utilisateur;
import java.util.Optional;

public interface UtilisateurDao {
    Utilisateur creer(Utilisateur u);
    Optional<Utilisateur> trouverParId(Long id);
    Optional<Utilisateur> trouverParEmail(String email);
    void mettreAJourRole(Long id, sn.isep.marketplace.modele.Role role);
}
