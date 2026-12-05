# Partie 7 – Analyse de l’architecture initiale

Projet de départ : https://github.com/slamalotfi/univ (état du dépôt au commit `d3cac65`).

## 7.1 Modules fonctionnels et composants techniques

Le projet initial contient **un seul `pom.xml` et un seul dossier `src`**, mais six processus Spring Boot distincts, chacun lancé avec sa propre classe `main` et son propre profil Spring :

| Composant | Classe de démarrage (`com.ecommerce.launchers`) | Profil | Port | Code métier |
|---|---|---|---|---|
| Eureka Server | `EurekaApplication` | `eureka` | 8761 | – |
| Config Server | `ConfigApplication` | `config,native` | 8888 | – |
| Gateway | `GatewayApplication` | `gateway` | 9000 | – |
| Catalogue | `CatalogueApplication` | `catalogue` | 8081 | `com.ecommerce.univ.catalogue` |
| Commande | `CommandeApplication` | `commande` | 8082 | `com.ecommerce.univ.commande` |
| Paiement | `PaiementApplication` | `paiement` | 8083 | `com.ecommerce.univ.paiement` |

Chaque module métier est déjà organisé en couches : `controller`, `service`, `domain`, `repository`, `dto`, `exception`, plus `client` (OpenFeign) pour commande et paiement.

## 7.2 Dépendances partagées, classes principales, accès aux données et appels

**Dépendances partagées.** Le POM unique déclare toutes les dépendances pour les six processus : JPA, PostgreSQL, Web, Actuator, client **et serveur** Eureka, Config **Server**, OpenFeign, Gateway, Springdoc, Jersey (4 dépendances), Lombok (non utilisé dans le code) et JUnit 4 + 5.

Conséquences visibles dans le code :
- `application.properties` (commun) désactive par défaut Eureka, la Gateway et le Config client, puis chaque profil les réactive ;
- presque toutes les classes `main` excluent `FilterAutoConfiguration` de la Gateway, qui se chargerait sinon dans les services métier ;
- les services doivent restreindre le scan avec `scanBasePackages`, `@EntityScan` et `@EnableJpaRepositories` pour ne pas charger les entités des autres ;
- une classe `EurekaTransportConfig` (Jersey 3) est dupliquée dans quatre packages pour contourner un conflit de transport HTTP du client Eureka, conflit causé par la présence du serveur Eureka et de Jersey dans le même classpath ;
- le serveur Eureka et le Config Server embarquent JPA et le driver PostgreSQL alors qu’ils n’en ont pas besoin.

**Accès aux données.** Les trois services métier utilisent la **même base** PostgreSQL `ecommerce` (`localhost:5433`), configurée une seule fois dans `application.properties`. Les tables `produits`, `commandes`, `lignes_commande` et `paiements` vivent donc dans le même schéma, et rien n’empêche un service de lire les tables d’un autre.

**Appels entre composants.**
- `commande` → `catalogue` : `CatalogueClient` (OpenFeign, `@FeignClient(name = "catalogue-service")`) pour récupérer le nom et le prix des produits lors de la création d’une commande ;
- `paiement` → `commande` : `CommandeClient` (OpenFeign) pour récupérer le montant d’une commande lors d’un paiement ;
- Gateway → services : routes `lb://catalogue-service`, `lb://commande-service`, `lb://paiement-service`, résolues via Eureka.

**Autres constats.**
- Le Config Server existe, mais aucun service ne le consomme (`spring.cloud.config.enabled=false`). Les fichiers de `configurations/` ne sont donc jamais lus, et celui de la gateway utilise même d’anciens noms de propriétés.
- Le package de `catalogue/config/EurekaTransportConfig.java` est `com.ecommerce.catalogue.config`, ce qui ne correspond pas à son dossier.
- `ProduitService.getProduitById` utilise `orElseThrow()` sans exception métier : un produit inexistant renvoie une erreur 500 au lieu d’une 404.
- Les DTO n’ont aucune annotation de validation, et la dépendance `spring-boot-starter-validation` est absente.

## 7.3 Limites d’un module Maven partagé

- **Dépendances** : tous les processus embarquent toutes les bibliothèques. Les JAR sont plus lourds, la surface d’attaque est plus grande, et les auto-configurations entrent en conflit, ce qui oblige à multiplier les exclusions et les désactivations. Il est impossible de faire évoluer la version d’une bibliothèque pour un seul service.
- **Compilation** : la moindre modification dans un service oblige à recompiler et à retester l’ensemble du projet. Une erreur de compilation dans le paiement empêche de livrer le catalogue.
- **Déploiement indépendant** : il n’existe qu’un seul artefact (un seul JAR). Mettre à jour un service revient à reconstruire et redéployer un JAR qui contient les six, et on ne peut pas construire une image Docker propre à un seul service.
- **Couplage caché** : rien n’empêche une classe d’un service d’importer une classe d’un autre service, ni d’accéder à ses tables (base partagée). Les frontières entre services ne reposent que sur la discipline des développeurs.

## 7.4 Schémas

### Architecture initiale

```mermaid
flowchart TB
    client([Client HTTP]) --> gw

    subgraph projet["Projet Maven unique : 1 pom.xml, 1 src, 1 JAR"]
        direction TB
        eureka["Eureka Server :8761<br/>profil eureka"]
        config["Config Server :8888<br/>profil config,native<br/>(non utilisé)"]
        gw["Gateway :9000<br/>profil gateway"]
        cat["Catalogue :8081<br/>profil catalogue"]
        com["Commande :8082<br/>profil commande"]
        pai["Paiement :8083<br/>profil paiement"]
    end

    gw -- "lb://" --> cat
    gw -- "lb://" --> com
    gw -- "lb://" --> pai
    com -- "OpenFeign" --> cat
    pai -- "OpenFeign" --> com
    cat & com & pai & gw -. "enregistrement" .-> eureka

    db[("PostgreSQL : base unique ecommerce<br/>produits, commandes, lignes_commande, paiements")]
    cat --> db
    com --> db
    pai --> db
```

### Architecture microservices cible

```mermaid
flowchart TB
    client([Client HTTP]) --> gw

    subgraph docker["Réseau Docker univ-net (Docker Compose)"]
        direction TB
        eureka["discovery-service :8761<br/>(Eureka)"]
        config["config-service :8888<br/>(Spring Cloud Config)"]
        gw["gateway-service :9000"]

        cat["catalogue-service :8081"]
        com["commande-service :8082"]
        pai["paiement-service :8083"]

        dbc[("catalogue-db<br/>PostgreSQL")]
        dbo[("commande-db<br/>PostgreSQL")]
        dbp[("paiement-db<br/>PostgreSQL")]
    end

    gw -- "lb://catalogue-service" --> cat
    gw -- "lb://commande-service" --> com
    gw -- "lb://paiement-service" --> pai
    com -- "OpenFeign" --> cat
    pai -- "OpenFeign" --> com

    cat --> dbc
    com --> dbo
    pai --> dbp

    cat & com & pai & gw & config -. "enregistrement" .-> eureka
    cat & com & pai & gw -. "configuration" .-> config
```

Chaque bloc de la cible est une application Spring Boot autonome (son propre `pom.xml`, sa classe `main`, son JAR et son image Docker), et chaque service métier possède sa propre base.

## 7.5 Comparaison des deux organisations

| Critère | Projet initial (module partagé) | Architecture microservices cible |
|---|---|---|
| **Couplage** | Fort : un seul code source, une seule base, aucune frontière technique entre les services | Faible : chaque service est un projet séparé, avec sa base. Les échanges passent uniquement par des API REST |
| **Maintenance** | Toute modification touche le projet entier. Les dépendances inutiles et les exclusions rendent la configuration fragile | Chaque service ne contient que son code et ses dépendances. Une équipe peut le faire évoluer sans toucher aux autres |
| **Scalabilité** | Impossible de multiplier un seul service sans embarquer tout le code. La base unique devient un goulot d’étranglement | On peut lancer plusieurs instances d’un seul service (Eureka et la Gateway répartissent la charge), et chaque base peut être dimensionnée séparément |
| **Déploiement** | Un seul JAR pour les six processus : tout est reconstruit et redéployé ensemble | Un JAR et une image Docker par service : chaque service peut être construit, déployé et redémarré seul |
