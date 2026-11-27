package sn.isep.marketplace.modele;

import java.math.BigDecimal;

public class Offre {
    private Long id;
    private Long produitId;
    private Long boutiqueId;
    private BigDecimal prix;
    private int stockPhysique;
    private int stockReserve;
    private int seuilAlerte;
    private EtatProduit etat;
    private boolean active;
    private int version;

    public Offre() {}

    public int getStockDisponible() {
        return stockPhysique - stockReserve;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getProduitId() { return produitId; }
    public void setProduitId(Long produitId) { this.produitId = produitId; }
    public Long getBoutiqueId() { return boutiqueId; }
    public void setBoutiqueId(Long boutiqueId) { this.boutiqueId = boutiqueId; }
    public BigDecimal getPrix() { return prix; }
    public void setPrix(BigDecimal prix) { this.prix = prix; }
    public int getStockPhysique() { return stockPhysique; }
    public void setStockPhysique(int stockPhysique) { this.stockPhysique = stockPhysique; }
    public int getStockReserve() { return stockReserve; }
    public void setStockReserve(int stockReserve) { this.stockReserve = stockReserve; }
    public int getSeuilAlerte() { return seuilAlerte; }
    public void setSeuilAlerte(int seuilAlerte) { this.seuilAlerte = seuilAlerte; }
    public EtatProduit getEtat() { return etat; }
    public void setEtat(EtatProduit etat) { this.etat = etat; }
    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
    public int getVersion() { return version; }
    public void setVersion(int version) { this.version = version; }
}
