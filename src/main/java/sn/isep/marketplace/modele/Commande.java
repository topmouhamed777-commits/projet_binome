package sn.isep.marketplace.modele;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class Commande {
    private Long id;
    private String reference;
    private Long clientId;
    private String adresseLivraison;
    private StatutCommande statut;
    private BigDecimal montantTotal;
    private LocalDateTime dateCreation;
    private LocalDateTime dateExpiration;
    private List<SousCommande> sousCommandes = new ArrayList<>();

    public Commande() {}

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getReference() { return reference; }
    public void setReference(String reference) { this.reference = reference; }
    public Long getClientId() { return clientId; }
    public void setClientId(Long clientId) { this.clientId = clientId; }
    public String getAdresseLivraison() { return adresseLivraison; }
    public void setAdresseLivraison(String adresseLivraison) { this.adresseLivraison = adresseLivraison; }
    public StatutCommande getStatut() { return statut; }
    public void setStatut(StatutCommande statut) { this.statut = statut; }
    public BigDecimal getMontantTotal() { return montantTotal; }
    public void setMontantTotal(BigDecimal montantTotal) { this.montantTotal = montantTotal; }
    public LocalDateTime getDateCreation() { return dateCreation; }
    public void setDateCreation(LocalDateTime dateCreation) { this.dateCreation = dateCreation; }
    public LocalDateTime getDateExpiration() { return dateExpiration; }
    public void setDateExpiration(LocalDateTime dateExpiration) { this.dateExpiration = dateExpiration; }
    public List<SousCommande> getSousCommandes() { return sousCommandes; }
    public void setSousCommandes(List<SousCommande> sousCommandes) { this.sousCommandes = sousCommandes; }
}
