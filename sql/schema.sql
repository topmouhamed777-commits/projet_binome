-- Schema MySQL pour la Place de Marche Multi-Vendeurs
CREATE DATABASE IF NOT EXISTS place_marche
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE place_marche;

SET FOREIGN_KEY_CHECKS = 0;
DROP TABLE IF EXISTS avis;
DROP TABLE IF EXISTS evenement_suivi;
DROP TABLE IF EXISTS expedition;
DROP TABLE IF EXISTS paiement;
DROP TABLE IF EXISTS ligne_commande;
DROP TABLE IF EXISTS sous_commande;
DROP TABLE IF EXISTS commande;
DROP TABLE IF EXISTS panier_item;
DROP TABLE IF EXISTS mouvement_stock;
DROP TABLE IF EXISTS offre;
DROP TABLE IF EXISTS produit;
DROP TABLE IF EXISTS categorie;
DROP TABLE IF EXISTS boutique;
DROP TABLE IF EXISTS adresse;
DROP TABLE IF EXISTS utilisateur;
SET FOREIGN_KEY_CHECKS = 1;

-- 1. Utilisateurs (Clients, Vendeurs, Administrateurs)
CREATE TABLE utilisateur (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    nom VARCHAR(120) NOT NULL,
    email VARCHAR(180) NOT NULL UNIQUE,
    mot_de_passe_hash VARCHAR(255) NOT NULL,
    telephone VARCHAR(40),
    role ENUM('CLIENT', 'VENDEUR', 'ADMIN') NOT NULL DEFAULT 'CLIENT',
    date_creation DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB;

-- 2. Adresses de livraison (EF-04)
CREATE TABLE adresse (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    utilisateur_id BIGINT NOT NULL,
    libelle VARCHAR(80) NOT NULL,
    rue VARCHAR(255) NOT NULL,
    ville VARCHAR(100) NOT NULL,
    telephone VARCHAR(40),
    est_defaut BOOLEAN NOT NULL DEFAULT FALSE,
    CONSTRAINT fk_adresse_user FOREIGN KEY (utilisateur_id) REFERENCES utilisateur(id) ON DELETE CASCADE,
    INDEX idx_adresse_user (utilisateur_id)
) ENGINE=InnoDB;

-- 3. Boutiques vendeurs (EF-02, EF-03, RG-01, RG-08)
CREATE TABLE boutique (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    vendeur_id BIGINT NOT NULL UNIQUE,
    nom VARCHAR(150) NOT NULL,
    description TEXT,
    coordonnees_reversement VARCHAR(255) NOT NULL,
    statut ENUM('EN_ATTENTE', 'VALIDEE', 'SUSPENDUE') NOT NULL DEFAULT 'EN_ATTENTE',
    taux_commission DECIMAL(5,2) NULL,
    date_creation DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_boutique_vendeur FOREIGN KEY (vendeur_id) REFERENCES utilisateur(id) ON DELETE CASCADE,
    INDEX idx_boutique_statut (statut)
) ENGINE=InnoDB;

-- 4. Arbre des categories (EF-05, RG-08)
CREATE TABLE categorie (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    nom VARCHAR(120) NOT NULL,
    parent_id BIGINT NULL,
    taux_commission DECIMAL(5,2) NULL,
    CONSTRAINT fk_categorie_parent FOREIGN KEY (parent_id) REFERENCES categorie(id) ON DELETE SET NULL,
    INDEX idx_categorie_parent (parent_id)
) ENGINE=InnoDB;

-- 5. Fiches produits (EF-06, EF-09, EF-10)
CREATE TABLE produit (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    nom VARCHAR(200) NOT NULL,
    description TEXT,
    marque VARCHAR(100),
    categorie_id BIGINT NOT NULL,
    couleur VARCHAR(60),
    taille VARCHAR(40),
    matiere VARCHAR(80),
    date_creation DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_produit_cat FOREIGN KEY (categorie_id) REFERENCES categorie(id),
    INDEX idx_produit_cat (categorie_id),
    INDEX idx_produit_marque (marque),
    INDEX idx_produit_attrs (couleur, taille, matiere),
    FULLTEXT INDEX ft_produit_recherche (nom, description)
) ENGINE=InnoDB;

-- 6. Offres vendeurs sur les produits (EF-07, EF-08, RG-02, RG-03, RG-07)
CREATE TABLE offre (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    produit_id BIGINT NOT NULL,
    boutique_id BIGINT NOT NULL,
    prix DECIMAL(12,2) NOT NULL,
    stock_physique INT NOT NULL DEFAULT 0,
    stock_reserve INT NOT NULL DEFAULT 0,
    seuil_alerte INT NOT NULL DEFAULT 5,
    etat ENUM('NEUF', 'OCCASION') NOT NULL DEFAULT 'NEUF',
    active BOOLEAN NOT NULL DEFAULT TRUE,
    version INT NOT NULL DEFAULT 0,
    CONSTRAINT fk_offre_produit FOREIGN KEY (produit_id) REFERENCES produit(id),
    CONSTRAINT fk_offre_boutique FOREIGN KEY (boutique_id) REFERENCES boutique(id),
    CONSTRAINT chk_stock_physique CHECK (stock_physique >= 0),
    CONSTRAINT chk_stock_reserve CHECK (stock_reserve >= 0),
    CONSTRAINT chk_stock_dispo CHECK (stock_physique >= stock_reserve),
    UNIQUE KEY uq_boutique_produit_etat (boutique_id, produit_id, etat),
    INDEX idx_offre_catalogue (active, etat, prix, produit_id),
    INDEX idx_offre_produit (produit_id, active),
    INDEX idx_offre_boutique (boutique_id, active)
) ENGINE=InnoDB;

-- 7. Historique des mouvements de stock (EF-13)
CREATE TABLE mouvement_stock (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    offre_id BIGINT NOT NULL,
    type_mouvement ENUM('ENTREE', 'SORTIE', 'RESERVATION', 'LIBERATION', 'AJUSTEMENT') NOT NULL,
    quantite INT NOT NULL,
    commentaire VARCHAR(255),
    date_mouvement DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_mvt_offre FOREIGN KEY (offre_id) REFERENCES offre(id) ON DELETE CASCADE,
    INDEX idx_mvt_offre_date (offre_id, date_mouvement)
) ENGINE=InnoDB;

-- 8. Panier client (EF-16)
CREATE TABLE panier_item (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    client_id BIGINT NOT NULL,
    offre_id BIGINT NOT NULL,
    quantite INT NOT NULL,
    CONSTRAINT fk_panier_client FOREIGN KEY (client_id) REFERENCES utilisateur(id) ON DELETE CASCADE,
    CONSTRAINT fk_panier_offre FOREIGN KEY (offre_id) REFERENCES offre(id) ON DELETE CASCADE,
    UNIQUE KEY uq_panier_client_offre (client_id, offre_id)
) ENGINE=InnoDB;

-- 9. Commandes globales (EF-17, RG-06, RG-12)
CREATE TABLE commande (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    reference VARCHAR(40) NOT NULL UNIQUE,
    client_id BIGINT NOT NULL,
    adresse_livraison VARCHAR(350) NOT NULL,
    statut ENUM('EN_ATTENTE', 'PAYEE', 'EN_PREPARATION', 'EXPEDIEE', 'LIVREE', 'ANNULEE', 'EXPIREE') NOT NULL DEFAULT 'EN_ATTENTE',
    montant_total DECIMAL(12,2) NOT NULL,
    date_creation DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    date_expiration DATETIME NOT NULL,
    CONSTRAINT fk_cmd_client FOREIGN KEY (client_id) REFERENCES utilisateur(id),
    INDEX idx_cmd_client_date (client_id, date_creation),
    INDEX idx_cmd_statut_exp (statut, date_expiration)
) ENGINE=InnoDB;

-- 10. Sous-commandes par vendeur (EF-17, RG-13)
CREATE TABLE sous_commande (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    commande_id BIGINT NOT NULL,
    boutique_id BIGINT NOT NULL,
    statut ENUM('EN_ATTENTE', 'PAYEE', 'EN_PREPARATION', 'EXPEDIEE', 'LIVREE', 'ANNULEE', 'EXPIREE') NOT NULL DEFAULT 'EN_ATTENTE',
    sous_total DECIMAL(12,2) NOT NULL,
    commission_totale DECIMAL(12,2) NOT NULL,
    net_vendeur DECIMAL(12,2) NOT NULL,
    date_creation DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_sc_cmd FOREIGN KEY (commande_id) REFERENCES commande(id) ON DELETE CASCADE,
    CONSTRAINT fk_sc_boutique FOREIGN KEY (boutique_id) REFERENCES boutique(id),
    INDEX idx_sc_cmd (commande_id),
    INDEX idx_sc_boutique_statut (boutique_id, statut, date_creation)
) ENGINE=InnoDB;

-- 11. Lignes de commande figees (RG-05, RG-09)
CREATE TABLE ligne_commande (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    sous_commande_id BIGINT NOT NULL,
    offre_id BIGINT NOT NULL,
    nom_produit_snapshot VARCHAR(200) NOT NULL,
    prix_unitaire DECIMAL(12,2) NOT NULL,
    quantite INT NOT NULL,
    taux_commission DECIMAL(5,2) NOT NULL,
    montant_commission DECIMAL(12,2) NOT NULL,
    montant_net_vendeur DECIMAL(12,2) NOT NULL,
    CONSTRAINT fk_lc_sc FOREIGN KEY (sous_commande_id) REFERENCES sous_commande(id) ON DELETE CASCADE,
    CONSTRAINT fk_lc_offre FOREIGN KEY (offre_id) REFERENCES offre(id),
    INDEX idx_lc_sc (sous_commande_id)
) ENGINE=InnoDB;

-- 12. Paiements (EF-20, EF-21, EF-24, RG-10)
CREATE TABLE paiement (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    commande_id BIGINT NOT NULL,
    transaction_id VARCHAR(100) NOT NULL UNIQUE,
    montant DECIMAL(12,2) NOT NULL,
    statut ENUM('EN_ATTENTE', 'SUCCES', 'ECHEC', 'REMBOURSE') NOT NULL,
    passerelle VARCHAR(60) NOT NULL,
    date_paiement DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_paiement_cmd FOREIGN KEY (commande_id) REFERENCES commande(id),
    INDEX idx_paiement_cmd (commande_id)
) ENGINE=InnoDB;

-- 13. Expeditions (EF-25)
CREATE TABLE expedition (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    sous_commande_id BIGINT NOT NULL UNIQUE,
    transporteur VARCHAR(80) NOT NULL,
    numero_suivi VARCHAR(80) NOT NULL UNIQUE,
    date_creation DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_exp_sc FOREIGN KEY (sous_commande_id) REFERENCES sous_commande(id)
) ENGINE=InnoDB;

-- 14. Evenements de suivi colis (EF-26, EF-27)
CREATE TABLE evenement_suivi (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    expedition_id BIGINT NOT NULL,
    statut ENUM('PREPAREE', 'EXPEDIEE', 'EN_TRANSIT', 'LIVREE', 'ECHEC') NOT NULL,
    description VARCHAR(255) NOT NULL,
    date_evenement DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_evt_exp FOREIGN KEY (expedition_id) REFERENCES expedition(id) ON DELETE CASCADE,
    INDEX idx_evt_exp_date (expedition_id, date_evenement)
) ENGINE=InnoDB;

-- 15. Avis clients (EF-28, RG-14)
CREATE TABLE avis (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    ligne_commande_id BIGINT NOT NULL UNIQUE,
    client_id BIGINT NOT NULL,
    offre_id BIGINT NOT NULL,
    note INT NOT NULL,
    commentaire TEXT,
    date_avis DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_avis_lc FOREIGN KEY (ligne_commande_id) REFERENCES ligne_commande(id),
    CONSTRAINT fk_avis_client FOREIGN KEY (client_id) REFERENCES utilisateur(id),
    CONSTRAINT fk_avis_offre FOREIGN KEY (offre_id) REFERENCES offre(id),
    CONSTRAINT chk_avis_note CHECK (note BETWEEN 1 AND 5),
    INDEX idx_avis_offre (offre_id)
) ENGINE=InnoDB;
