package sn.isep.marketplace.modele;

public class PanierItem {
    private Long id;
    private Long clientId;
    private Long offreId;
    private int quantite;

    public PanierItem() {}

    public PanierItem(Long clientId, Long offreId, int quantite) {
        this.clientId = clientId;
        this.offreId = offreId;
        this.quantite = quantite;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getClientId() { return clientId; }
    public void setClientId(Long clientId) { this.clientId = clientId; }
    public Long getOffreId() { return offreId; }
    public void setOffreId(Long offreId) { this.offreId = offreId; }
    public int getQuantite() { return quantite; }
    public void setQuantite(int quantite) { this.quantite = quantite; }
}
