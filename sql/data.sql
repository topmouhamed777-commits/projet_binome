-- Jeu de donnees leger de demonstration (complementaire a PeuplementDonnees)
USE place_marche;

INSERT IGNORE INTO categorie (id, nom, parent_id, taux_commission) VALUES
(1, 'Electronique', NULL, 10.00),
(2, 'Mode & Textile', NULL, 12.00),
(3, 'Artisanat Local', NULL, 8.00),
(4, 'Smartphones', 1, 10.00),
(5, 'Chaussures', 2, 12.00);
