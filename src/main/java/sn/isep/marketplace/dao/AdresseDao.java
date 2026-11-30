package sn.isep.marketplace.dao;

import sn.isep.marketplace.modele.Adresse;
import java.util.List;
import java.util.Optional;

public interface AdresseDao {
    Adresse creer(Adresse adresse);
    List<Adresse> listerParUtilisateur(Long utilisateurId);
    Optional<Adresse> trouverParId(Long id);
    void definirParDefaut(Long utilisateurId, Long adresseId);
    void supprimer(Long id, Long utilisateurId);
}
