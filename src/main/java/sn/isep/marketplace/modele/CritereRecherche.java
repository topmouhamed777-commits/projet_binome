package sn.isep.marketplace.modele;

import java.math.BigDecimal;

public class CritereRecherche {
    public enum Tri {
        PERTINENCE, PRIX_CROISSANT, PRIX_DECROISSANT, NOUVEAUTE
    }

    private String motCle;
    private Long categorieId;
    private BigDecimal prixMin;
    private BigDecimal prixMax;
    private Long boutiqueId;
    private String marque;
    private String couleur;
    private String taille;
    private String matiere;
    private boolean disponibleUniquement;
    private Double noteMin;
    private Tri tri = Tri.NOUVEAUTE;
    private int page = 0;
    private int taillePage = 20;
    private Long curseurId; // pour pagination keyset

    public String getMotCle() { return motCle; }
    public void setMotCle(String motCle) { this.motCle = motCle; }
    public Long getCategorieId() { return categorieId; }
    public void setCategorieId(Long categorieId) { this.categorieId = categorieId; }
    public BigDecimal getPrixMin() { return prixMin; }
    public void setPrixMin(BigDecimal prixMin) { this.prixMin = prixMin; }
    public BigDecimal getPrixMax() { return prixMax; }
    public void setPrixMax(BigDecimal prixMax) { this.prixMax = prixMax; }
    public Long getBoutiqueId() { return boutiqueId; }
    public void setBoutiqueId(Long boutiqueId) { this.boutiqueId = boutiqueId; }
    public String getMarque() { return marque; }
    public void setMarque(String marque) { this.marque = marque; }
    public String getCouleur() { return couleur; }
    public void setCouleur(String couleur) { this.couleur = couleur; }
    public String getTaille() { return taille; }
    public void setTaille(String taille) { this.taille = taille; }
    public String getMatiere() { return matiere; }
    public void setMatiere(String matiere) { this.matiere = matiere; }
    public boolean isDisponibleUniquement() { return disponibleUniquement; }
    public void setDisponibleUniquement(boolean disponibleUniquement) { this.disponibleUniquement = disponibleUniquement; }
    public Double getNoteMin() { return noteMin; }
    public void setNoteMin(Double noteMin) { this.noteMin = noteMin; }
    public Tri getTri() { return tri; }
    public void setTri(Tri tri) { this.tri = tri != null ? tri : Tri.NOUVEAUTE; }
    public int getPage() { return Math.max(0, page); }
    public void setPage(int page) { this.page = Math.max(0, page); }
    public int getTaillePage() { return Math.min(50, Math.max(1, taillePage)); }
    public void setTaillePage(int taillePage) { this.taillePage = Math.min(50, Math.max(1, taillePage)); }
    public Long getCurseurId() { return curseurId; }
    public void setCurseurId(Long curseurId) { this.curseurId = curseurId; }
}
