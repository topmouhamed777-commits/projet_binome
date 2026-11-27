package sn.isep.marketplace.modele;

public class Adresse {
    private Long id;
    private Long utilisateurId;
    private String libelle;
    private String rue;
    private String ville;
    private String telephone;
    private boolean estDefaut;

    public Adresse() {}

    public Adresse(Long utilisateurId, String libelle, String rue, String ville, String telephone, boolean estDefaut) {
        this.utilisateurId = utilisateurId;
        this.libelle = libelle;
        this.rue = rue;
        this.ville = ville;
        this.telephone = telephone;
        this.estDefaut = estDefaut;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getUtilisateurId() { return utilisateurId; }
    public void setUtilisateurId(Long utilisateurId) { this.utilisateurId = utilisateurId; }
    public String getLibelle() { return libelle; }
    public void setLibelle(String libelle) { this.libelle = libelle; }
    public String getRue() { return rue; }
    public void setRue(String rue) { this.rue = rue; }
    public String getVille() { return ville; }
    public void setVille(String ville) { this.ville = ville; }
    public String getTelephone() { return telephone; }
    public void setTelephone(String telephone) { this.telephone = telephone; }
    public boolean isEstDefaut() { return estDefaut; }
    public void setEstDefaut(boolean estDefaut) { this.estDefaut = estDefaut; }

    public String formaterComplet() {
        return libelle + " - " + rue + ", " + ville + (telephone != null && !telephone.isBlank() ? " (" + telephone + ")" : "");
    }

    @Override
    public String toString() {
        return formaterComplet() + (estDefaut ? " [Par defaut]" : "");
    }
}
