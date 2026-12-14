# Place de Marché Multi-Vendeurs (ISEP Market)

Application de bureau Java 17+ (Swing, JDBC, MySQL, Maven) réalisée en binôme dans le cadre du projet ISEP Amadou Trawaré — Diamniadio.

## Équipe (Binôme)
- **Mouhamed** (`topmouhamed777`) : Architecture Maven, schéma MySQL, couche modèle/DAO, recherche à facettes, performance & benchmark.
- **Mouhamed Niang** (`waloniang10-creator`) : Couche service & transactions JDBC, paiement/commissions, livraison/suivi, interface Swing & impression.

## Prérequis
- **JDK 17+** (testé avec JDK 26)
- **Maven 3.9+**
- **MySQL 8+** (ou MySQL 9.x)

## Installation de la base de données
1. Créer la base et les tables :
   ```bash
   mysql -u root -p < sql/schema.sql
   ```
2. Peupler la base (jeu de données complet : 60 vendeurs, 20 000 produits, 50 000 offres, 10 000 commandes + comptes de test) :
   ```bash
   mvn exec:java -Dexec.mainClass="sn.isep.marketplace.perf.PeuplementDonnees"
   ```
   *(Ou charger le petit jeu de démonstration `sql/data.sql`)*

## Configuration (`src/main/resources/config.properties`)
Adapter si besoin `db.url`, `db.user`, `db.password`, `db.pool.size`, `cache.ttl.seconds` et `commission.default.rate`.
Un fichier `config.properties` placé à la racine d'exécution surcharge automatiquement la configuration interne (utile pour le déploiement du JAR).

## Commandes Maven
- Compiler : `mvn clean compile`
- Lancer les tests (RG-01 à RG-15) : `mvn test`
- Packager le JAR exécutable : `mvn package`
- Lancer l'application Swing : `mvn exec:java`
- Lancer le JAR exécutable : `java -jar target/place-marche-1.0.0.jar`
- Lancer l'injecteur de charge : `mvn exec:java -Dexec.mainClass="sn.isep.marketplace.perf.InjecteurCharge"`

## Comptes de test (après peuplement)
| Rôle | E-mail | Mot de passe |
|---|---|---|
| Administrateur | `admin@marche.sn` | `admin123` |
| Vendeur 1 | `vendeur1@marche.sn` | `vendeur123` |
| Vendeur 2 | `vendeur2@marche.sn` | `vendeur123` |
| Client | `client1@marche.sn` | `client123` |

## Documentation (`docs/`)
- [Diagramme de cas d'utilisation](docs/diagramme_cas_utilisation.puml)
- [Diagramme de classes](docs/diagramme_classes.puml)
- [Modèle relationnel et correspondance EF/RG](docs/modele_relationnel.md)
- [Rapport de performance](docs/rapport_performance.md)
