package sn.isep.marketplace.modele;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class SousCommande {
    private Long id;
    private Long commandeId;
    private Long boutiqueId;
    private String nomBoutique;
    private StatutCommande statut;
    private BigDecimal sousTotal;
    private BigDecimal commissionTotale;
    private BigDecimal netVendeur;
    private LocalDateTime dateCreation;
    private List<LigneCommande> lignes = new ArrayList<>();

    public SousCommande() {}

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getCommandeId() { return commandeId; }
    public void setCommandeId(Long commandeId) { this.commandeId = commandeId; }
    public Long getBoutiqueId() { return boutiqueId; }
    public void setBoutiqueId(Long boutiqueId) { this.boutiqueId = boutiqueId; }
    public String getNomBoutique() { return nomBoutique; }
    public void setNomBoutique(String nomBoutique) { this.nomBoutique = nomBoutique; }
    public StatutCommande getStatut() { return statut; }
    public void setStatut(StatutCommande statut) { this.statut = statut; }
    public BigDecimal getSousTotal() { return sousTotal; }
    public void setSousTotal(BigDecimal sousTotal) { this.sousTotal = sousTotal; }
    public BigDecimal getCommissionTotale() { return commissionTotale; }
    public void setCommissionTotale(BigDecimal commissionTotale) { this.commissionTotale = commissionTotale; }
    public BigDecimal getNetVendeur() { return netVendeur; }
    public void setNetVendeur(BigDecimal netVendeur) { this.netVendeur = netVendeur; }
    public LocalDateTime getDateCreation() { return dateCreation; }
    public void setDateCreation(LocalDateTime dateCreation) { this.dateCreation = dateCreation; }
    public List<LigneCommande> getLignes() { return lignes; }
    public void setLignes(List<LigneCommande> lignes) { this.lignes = lignes; }
}
