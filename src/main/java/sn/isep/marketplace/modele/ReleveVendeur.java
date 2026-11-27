package sn.isep.marketplace.modele;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class ReleveVendeur {
    private Boutique boutique;
    private LocalDate debut;
    private LocalDate fin;
    private BigDecimal chiffreAffairesBrut = BigDecimal.ZERO;
    private BigDecimal commissions = BigDecimal.ZERO;
    private BigDecimal montantNetAReverser = BigDecimal.ZERO;
    private List<SousCommande> sousCommandes = new ArrayList<>();

    public Boutique getBoutique() { return boutique; }
    public void setBoutique(Boutique boutique) { this.boutique = boutique; }
    public LocalDate getDebut() { return debut; }
    public void setDebut(LocalDate debut) { this.debut = debut; }
    public LocalDate getFin() { return fin; }
    public void setFin(LocalDate fin) { this.fin = fin; }
    public BigDecimal getChiffreAffairesBrut() { return chiffreAffairesBrut; }
    public void setChiffreAffairesBrut(BigDecimal chiffreAffairesBrut) { this.chiffreAffairesBrut = chiffreAffairesBrut; }
    public BigDecimal getCommissions() { return commissions; }
    public void setCommissions(BigDecimal commissions) { this.commissions = commissions; }
    public BigDecimal getMontantNetAReverser() { return montantNetAReverser; }
    public void setMontantNetAReverser(BigDecimal montantNetAReverser) { this.montantNetAReverser = montantNetAReverser; }
    public List<SousCommande> getSousCommandes() { return sousCommandes; }
    public void setSousCommandes(List<SousCommande> sousCommandes) { this.sousCommandes = sousCommandes; }
}
