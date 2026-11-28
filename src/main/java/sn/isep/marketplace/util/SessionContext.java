package sn.isep.marketplace.util;

import sn.isep.marketplace.modele.Role;
import sn.isep.marketplace.modele.Utilisateur;

public final class SessionContext {
    private static volatile Utilisateur utilisateurConnecte;

    private SessionContext() {}

    public static Utilisateur getUtilisateurConnecte() {
        return utilisateurConnecte;
    }

    public static void setUtilisateurConnecte(Utilisateur utilisateur) {
        utilisateurConnecte = utilisateur;
    }

    public static void deconnecter() {
        utilisateurConnecte = null;
    }

    public static boolean estConnecte() {
        return utilisateurConnecte != null;
    }

    public static boolean aRole(Role role) {
        return utilisateurConnecte != null && utilisateurConnecte.getRole() == role;
    }
}
