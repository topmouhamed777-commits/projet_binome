package sn.isep.marketplace.modele;

import java.time.LocalDateTime;

public class MouvementStock {
    private Long id;
    private Long offreId;
    private TypeMouvement typeMouvement;
    private int quantite;
    private String commentaire;
    private LocalDateTime dateMouvement;

    public MouvementStock() {}

    public MouvementStock(Long offreId, TypeMouvement typeMouvement, int quantite, String commentaire) {
        this.offreId = offreId;
        this.typeMouvement = typeMouvement;
        this.quantite = quantite;
        this.commentaire = commentaire;
        this.dateMouvement = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getOffreId() { return offreId; }
    public void setOffreId(Long offreId) { this.offreId = offreId; }
    public TypeMouvement getTypeMouvement() { return typeMouvement; }
    public void setTypeMouvement(TypeMouvement typeMouvement) { this.typeMouvement = typeMouvement; }
    public int getQuantite() { return quantite; }
    public void setQuantite(int quantite) { this.quantite = quantite; }
    public String getCommentaire() { return commentaire; }
    public void setCommentaire(String commentaire) { this.commentaire = commentaire; }
    public LocalDateTime getDateMouvement() { return dateMouvement; }
    public void setDateMouvement(LocalDateTime dateMouvement) { this.dateMouvement = dateMouvement; }
}
