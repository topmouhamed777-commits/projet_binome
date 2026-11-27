package sn.isep.marketplace.modele;

import java.math.BigDecimal;

public class Categorie {
    private Long id;
    private String nom;
    private Long parentId;
    private BigDecimal tauxCommission;

    public Categorie() {}

    public Categorie(Long id, String nom, Long parentId, BigDecimal tauxCommission) {
        this.id = id;
        this.nom = nom;
        this.parentId = parentId;
        this.tauxCommission = tauxCommission;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getNom() { return nom; }
    public void setNom(String nom) { this.nom = nom; }
    public Long getParentId() { return parentId; }
    public void setParentId(Long parentId) { this.parentId = parentId; }
    public BigDecimal getTauxCommission() { return tauxCommission; }
    public void setTauxCommission(BigDecimal tauxCommission) { this.tauxCommission = tauxCommission; }

    @Override
    public String toString() {
        return nom;
    }
}
