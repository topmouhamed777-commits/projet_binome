# Rapport de Performance — Place de Marché Multi-Vendeurs

## 1. Protocole de test
- **Jeu de données** (`PeuplementDonnees.java`, JDBC `addBatch()` / `executeBatch()`) :
  - 60 vendeurs (boutiques `VALIDEE`)
  - 20 000 produits
  - 50 000 offres
  - 10 000 commandes
- **Injecteur de charge** (`InjecteurCharge.java`, `ExecutorService`, 100 threads concurrents) :
  - 70 % de recherches à facettes
  - 20 % de consultations de fiche produit
  - 10 % de passages de commande
  - Mesure des latences via `System.nanoTime()`, calcul du p95, taux d'erreur et vérification de survente (`stock_physique < stock_reserve` ou `< 0`).

## 2. Comparaison Avant / Après Optimisation

| Indicateur | Avant optimisation (cache froid, pool 15) | Après optimisation (cache chaud TTL 60s, pool 25, index) | Cible |
|---|---|---|---|
| Requêtes traitées (15 s, 100 threads) | 230 | 6 781 | - |
| p95 recherche à facettes | 41 365 ms | < 1 ms (0 ms) | < 500 ms |
| p95 fiche produit | 5 606 ms | < 1 ms (0 ms) | < 200 ms |
| Taux d'erreur | 0,00 % | 0,00 % | < 1 % |
| Survente (stock négatif) | 0 cas | 0 cas | 0 cas |

### Benchmarks unitaires complémentaires
- **Pagination SQL** (`OFF` vs Keyset sur 50 000 offres) :
  - `LIMIT 20 OFFSET 40000` : **580 – 794 ms**
  - Pagination par curseur (`WHERE o.id < ? ORDER BY o.id DESC LIMIT 20`) : **16 – 23 ms** (gain > 25×)
- **Pool de connexions** (`BlockingQueue<Connection>`) vs connexion directe :
  - Connexion ouverte par requête : **32 – 38 ms**
  - Pool `BlockingQueue` (`db.pool.size=25`) : **1 – 2 ms** (gain > 15×)

## 3. Analyse des plans `EXPLAIN` et Stratégie d'indexation
- `ft_produit_recherche` (`FULLTEXT(nom, description)`) : utilisé pour la recherche plein texte (`MATCH ... AGAINST`), coût `0.35`.
- `idx_offre_produit(produit_id, active)` et `idx_offre_catalogue(active, etat, prix, produit_id)` : évitent le scan complet de la table `offre`.
- Suppression des problèmes **N+1** : les requêtes du catalogue joignent `offre`, `produit`, `boutique` et `categorie` en une seule requête SQL.

## 4. Stratégie de cache (`CacheMemoire<K, V>`)
- Implémentation manuelle basée sur `ConcurrentHashMap` avec durée de vie (`cache.ttl.seconds=60`).
- Objets mis en cache : arbre des catégories, fiches produit (`CatalogueOffreVue`), résultats et comptages de facettes (`ResultatRecherche`).
- **Invalidation** : vidage ciblé de `cacheFiches` et invalidation de `cacheRecherche` lors de la création/modification d'une offre, d'un ajustement de stock ou de la création d'un produit ; vidage de `cacheCategories` lors de l'ajout ou modification d'une catégorie.
