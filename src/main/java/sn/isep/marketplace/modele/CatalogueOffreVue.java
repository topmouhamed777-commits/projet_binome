package sn.isep.marketplace.modele;

import java.math.BigDecimal;

public class CatalogueOffreVue {
    private Long offreId;
    private Long produitId;
    private String nomProduit;
    private String description;
    private String marque;
    private Long categorieId;
    private String nomCategorie;
    private String couleur;
    private String taille;
    private String matiere;
    private Long boutiqueId;
    private String nomBoutique;
    private BigDecimal prix;
    private int stockDisponible;
    private EtatProduit etat;
    private double noteMoyenne;

    public Long getOffreId() { return offreId; }
    public void setOffreId(Long offreId) { this.offreId = offreId; }
    public Long getProduitId() { return produitId; }
    public void setProduitId(Long produitId) { this.produitId = produitId; }
    public String getNomProduit() { return nomProduit; }
    public void setNomProduit(String nomProduit) { this.nomProduit = nomProduit; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public String getMarque() { return marque; }
    public void setMarque(String marque) { this.marque = marque; }
    public Long getCategorieId() { return categorieId; }
    public void setCategorieId(Long categorieId) { this.categorieId = categorieId; }
    public String getNomCategorie() { return nomCategorie; }
    public void setNomCategorie(String nomCategorie) { this.nomCategorie = nomCategorie; }
    public String getCouleur() { return couleur; }
    public void setCouleur(String couleur) { this.couleur = couleur; }
    public String getTaille() { return taille; }
    public void setTaille(String taille) { this.taille = taille; }
    public String getMatiere() { return matiere; }
    public void setMatiere(String matiere) { this.matiere = matiere; }
    public Long getBoutiqueId() { return boutiqueId; }
    public void setBoutiqueId(Long boutiqueId) { this.boutiqueId = boutiqueId; }
    public String getNomBoutique() { return nomBoutique; }
    public void setNomBoutique(String nomBoutique) { this.nomBoutique = nomBoutique; }
    public BigDecimal getPrix() { return prix; }
    public void setPrix(BigDecimal prix) { this.prix = prix; }
    public int getStockDisponible() { return stockDisponible; }
    public void setStockDisponible(int stockDisponible) { this.stockDisponible = stockDisponible; }
    public EtatProduit getEtat() { return etat; }
    public void setEtat(EtatProduit etat) { this.etat = etat; }
    public double getNoteMoyenne() { return noteMoyenne; }
    public void setNoteMoyenne(double noteMoyenne) { this.noteMoyenne = noteMoyenne; }
}
