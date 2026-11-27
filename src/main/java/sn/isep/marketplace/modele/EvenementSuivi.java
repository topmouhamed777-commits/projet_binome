package sn.isep.marketplace.modele;

import java.time.LocalDateTime;

public class EvenementSuivi {
    private Long id;
    private Long expeditionId;
    private StatutLivraison statut;
    private String description;
    private LocalDateTime dateEvenement;

    public EvenementSuivi() {}

    public EvenementSuivi(Long expeditionId, StatutLivraison statut, String description) {
        this.expeditionId = expeditionId;
        this.statut = statut;
        this.description = description;
        this.dateEvenement = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getExpeditionId() { return expeditionId; }
    public void setExpeditionId(Long expeditionId) { this.expeditionId = expeditionId; }
    public StatutLivraison getStatut() { return statut; }
    public void setStatut(StatutLivraison statut) { this.statut = statut; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public LocalDateTime getDateEvenement() { return dateEvenement; }
    public void setDateEvenement(LocalDateTime dateEvenement) { this.dateEvenement = dateEvenement; }
}
