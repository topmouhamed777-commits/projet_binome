package sn.isep.marketplace.modele;

import java.math.BigDecimal;
import java.math.RoundingMode;

public class LigneCommande {
    private Long id;
    private Long sousCommandeId;
    private Long offreId;
    private String nomProduitSnapshot;
    private BigDecimal prixUnitaire;
    private int quantite;
    private BigDecimal tauxCommission;
    private BigDecimal montantCommission;
    private BigDecimal montantNetVendeur;

    public LigneCommande() {}

    public BigDecimal getSousTotal() {
        return prixUnitaire.multiply(BigDecimal.valueOf(quantite)).setScale(2, RoundingMode.HALF_UP);
    }

    public void calculerMontants(BigDecimal tauxPourcent) {
        this.tauxCommission = tauxPourcent.setScale(2, RoundingMode.HALF_UP);
        BigDecimal sousTotal = getSousTotal();
        this.montantCommission = sousTotal.multiply(this.tauxCommission)
                .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
        this.montantNetVendeur = sousTotal.subtract(this.montantCommission).setScale(2, RoundingMode.HALF_UP);
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getSousCommandeId() { return sousCommandeId; }
    public void setSousCommandeId(Long sousCommandeId) { this.sousCommandeId = sousCommandeId; }
    public Long getOffreId() { return offreId; }
    public void setOffreId(Long offreId) { this.offreId = offreId; }
    public String getNomProduitSnapshot() { return nomProduitSnapshot; }
    public void setNomProduitSnapshot(String nomProduitSnapshot) { this.nomProduitSnapshot = nomProduitSnapshot; }
    public BigDecimal getPrixUnitaire() { return prixUnitaire; }
    public void setPrixUnitaire(BigDecimal prixUnitaire) { this.prixUnitaire = prixUnitaire; }
    public int getQuantite() { return quantite; }
    public void setQuantite(int quantite) { this.quantite = quantite; }
    public BigDecimal getTauxCommission() { return tauxCommission; }
    public void setTauxCommission(BigDecimal tauxCommission) { this.tauxCommission = tauxCommission; }
    public BigDecimal getMontantCommission() { return montantCommission; }
    public void setMontantCommission(BigDecimal montantCommission) { this.montantCommission = montantCommission; }
    public BigDecimal getMontantNetVendeur() { return montantNetVendeur; }
    public void setMontantNetVendeur(BigDecimal montantNetVendeur) { this.montantNetVendeur = montantNetVendeur; }
}
