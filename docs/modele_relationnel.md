# Modèle Relationnel MySQL et Correspondance Exigences / Règles

## 1. Choix de passage Objet → Relationnel

- **Énumérations (`Role`, `StatutBoutique`, `EtatProduit`, `TypeMouvement`, `StatutCommande`, `StatutPaiement`, `StatutLivraison`)** : mappées vers des colonnes `ENUM(...)` MySQL pour garantir l'intégrité des valeurs au niveau SGBD tout en restant lisibles.
- **Auto-association (`Categorie.parent`)** : clé étrangère `parent_id` nullable pointant vers `categorie(id)` (`ON DELETE SET NULL`), permettant un arbre de catégories à profondeur libre.
- **Relation Produit ↔ Boutique (plusieurs-à-plusieurs enrichie, EF-07)** : matérialisée par l'entité associative `offre` avec contrainte d'unicité `UNIQUE(boutique_id, produit_id, etat)` (RG-02).
- **Compositions (`Commande *-- SousCommande *-- LigneCommande`, `Utilisateur *-- Adresse`, `Offre *-- MouvementStock`, `Expedition *-- EvenementSuivi`)** : clés étrangères `NOT NULL` avec `ON DELETE CASCADE` lorsque la suppression du parent entraîne celle des enfants.
- **Montants et dates** : `DECIMAL(12,2)` (Java `BigDecimal`) et `DATETIME` (Java `LocalDateTime`).
- **Concurrence (RG-07)** : colonne `version INT` sur `offre` pour le verrouillage optimiste (`UPDATE offre SET ... , version = version + 1 WHERE id = ? AND version = ?`) combinée à `SELECT ... FOR UPDATE` dans la transaction JDBC.

## 2. Correspondance Classes ↔ Exigences (EF) et Règles (RG)

| Classe métier | Exigences couvertes | Règles de gestion |
|---|---|---|
| `Utilisateur`, `Adresse` | EF-01, EF-04, EF-29 | RG-15 (PBKDF2, contrôle rôle) |
| `Boutique` | EF-02, EF-03, EF-23, EF-31 | RG-01, RG-08 |
| `Categorie`, `Produit` | EF-05, EF-06, EF-09, EF-10, EF-11, EF-12 | RG-08 |
| `Offre`, `MouvementStock` | EF-07, EF-08, EF-13, EF-14, EF-15 | RG-01, RG-02, RG-03, RG-07 |
| `PanierItem` | EF-16 | RG-04 |
| `Commande`, `SousCommande`, `LigneCommande` | EF-17, EF-18, EF-19, EF-22, EF-32 | RG-05, RG-06, RG-09, RG-11, RG-12, RG-13 |
| `Paiement` | EF-20, EF-21, EF-24 | RG-10, RG-11 |
| `Expedition`, `EvenementSuivi` | EF-25, EF-26, EF-27 | RG-13 |
| `Avis` | EF-28 | RG-14 |
