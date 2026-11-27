package sn.isep.marketplace.modele;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class Paiement {
    private Long id;
    private Long commandeId;
    private String transactionId;
    private BigDecimal montant;
    private StatutPaiement statut;
    private String passerelle;
    private LocalDateTime datePaiement;

    public Paiement() {}

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getCommandeId() { return commandeId; }
    public void setCommandeId(Long commandeId) { this.commandeId = commandeId; }
    public String getTransactionId() { return transactionId; }
    public void setTransactionId(String transactionId) { this.transactionId = transactionId; }
    public BigDecimal getMontant() { return montant; }
    public void setMontant(BigDecimal montant) { this.montant = montant; }
    public StatutPaiement getStatut() { return statut; }
    public void setStatut(StatutPaiement statut) { this.statut = statut; }
    public String getPasserelle() { return passerelle; }
    public void setPasserelle(String passerelle) { this.passerelle = passerelle; }
    public LocalDateTime getDatePaiement() { return datePaiement; }
    public void setDatePaiement(LocalDateTime datePaiement) { this.datePaiement = datePaiement; }
}
