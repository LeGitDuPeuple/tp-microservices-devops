# Rapport – Migration de l’application e-commerce « univ » vers une architecture microservices

Sofiane SAHRAOUI – TD N°1 Conteneurisation et microservices

## 1. Objectif

Le projet de départ est une application e-commerce Spring Boot composée de six processus (Eureka, Config Server, Gateway, catalogue, commande, paiement) qui partagent un seul projet Maven et une seule base de données. L’objectif est de la transformer en six applications Spring Boot **autonomes**, avec une base PostgreSQL par service métier, puis de les conteneuriser avec Docker et de les orchestrer localement avec Docker Compose.

L’analyse détaillée du projet initial, les schémas avant/après et le tableau comparatif se trouvent dans [ANALYSE.md](ANALYSE.md).

## 2. Démarche de migration

1. **Analyse** du dépôt : identification des six processus, des dépendances partagées, de la base commune et des appels OpenFeign (voir ANALYSE.md).
2. **Création de six projets Maven autonomes** : `discovery-service`, `config-service`, `catalogue-service`, `commande-service`, `paiement-service` et `gateway-service`. Chacun a son propre `pom.xml`, sans POM parent interne commun : il choisit lui-même ses versions (Spring Boot 4.1.2, BOM Spring Cloud 2025.1.2, Java 21), ne déclare que les dépendances dont il a besoin, et possède sa classe principale, ses ressources, ses tests et son Maven Wrapper. Voir la section 2.1.
3. **Répartition du code existant** sans réécriture : les classes des packages `com.ecommerce.univ.catalogue`, `commande` et `paiement` ont été déplacées telles quelles dans leur service (`git mv`, l’historique est conservé).
4. **Suppression du code devenu inutile** : les six lanceurs du package `launchers`, les exclusions d’auto-configuration, les profils, et les classes `EurekaTransportConfig` (Jersey) qui ne servaient qu’à contourner les conflits du classpath partagé.
5. **Améliorations demandées par l’énoncé** : validation des entrées, gestion globale des erreurs complétée, tests unitaires, base dédiée par service, configuration centralisée réellement utilisée.
6. **Conteneurisation** : un Dockerfile par service, puis un `docker-compose.yml` avec les trois bases, les volumes, les healthchecks et l’ordre de démarrage.

### 2.1 Organisation Maven : des POM autonomes

Une première version de la migration utilisait un **projet multi-modules** : un POM parent commun à la racine centralisait les versions, et les six services étaient ses modules. Suite au retour du professeur, et conformément à la fiche « Maven et microservices », le projet a été réorganisé en **services avec POM autonomes** : le POM parent commun a été supprimé.

| Critère | Projet unique (initial) | Multi-modules (première version) | POM autonomes (version finale) |
|---|---|---|---|
| **POM du projet** | 1 seul | 1 parent + 6 enfants | 6 POM de service |
| **Versions des dépendances** | Communes aux six composants | Héritées du parent | Choisies par chaque service |
| **Artefacts Java** | 1 JAR commun | 6 JAR distincts | 6 JAR distincts |
| **Compilation** | Tout ensemble | Par module, depuis la racine | Par projet, dans le dossier du service |
| **Évolution d’une version** | Impacte les six composants | Modifier le parent impacte les six services | Un service peut changer de version sans toucher aux cinq autres |

Concrètement, chaque `pom.xml` de service :
- utilise comme parent `spring-boot-starter-parent`, un POM **externe** publié par Spring (et non un parent interne au projet), qui fournit les versions de Spring Boot et la configuration des plugins ;
- **importe le BOM** `spring-cloud-dependencies` dans son `<dependencyManagement>`, avec une version définie dans ses propres `<properties>` ;
- se compile seul, avec son propre Maven Wrapper : `cd catalogue-service && ./mvnw clean package`.

Le code Java, les Dockerfiles et les manifests Kubernetes n’ont pas eu besoin d’être modifiés : chaque service produisait déjà son propre JAR et sa propre image. Seuls deux fichiers d’outillage ont changé : `scripts/build-images.sh`, qui compile maintenant chaque service dans son propre dossier, et le `docker-compose.yml`, dont l’image du catalogue utilise un tag modifiable (`catalogue-service:${CATALOGUE_TAG:-1.0}`) pour le test pratique ci-dessous.

**Vérification de la compilation.** Après la suppression du POM parent et du Maven Wrapper de la racine, chaque service a été compilé seul, dans son dossier, avec `./mvnw -B clean package` :

| Service | Résultat | Tests | Durée |
|---|---|---|---|
| discovery-service | BUILD SUCCESS | 2 | 10,2 s |
| config-service | BUILD SUCCESS | 2 | 7,2 s |
| catalogue-service | BUILD SUCCESS | 7 | 9,0 s |
| commande-service | BUILD SUCCESS | 6 | 8,3 s |
| paiement-service | BUILD SUCCESS | 5 | 8,8 s |
| gateway-service | BUILD SUCCESS | 2 | 5,9 s |

Les 24 tests restent verts. Les images ont ensuite été reconstruites avec `./scripts/build-images.sh`, puis l’application a été démarrée avec `docker compose up -d` : les neuf conteneurs étaient `healthy` en 25 secondes environ, et `./scripts/test-api.sh` a réussi entièrement environ une minute plus tard.

**Test pratique : faire évoluer le catalogue** (fiche « Maven et microservices »)

Objectif : modifier le catalogue sans changer son contrat d’API, puis construire et déployer sa nouvelle image pendant que Commande et Paiement restent en fonctionnement.

1. **État de départ** : les neuf conteneurs tournent avec les images `1.0`. `catalogue-service`, `commande-service` et `paiement-service` ont démarré à 10:09:46 (heure UTC de `docker inspect`), et `GET /actuator/info` du catalogue renvoie `{}`.
2. **Modification du catalogue** : ajout de `management.info.env.enabled=true`, `info.app.name=catalogue-service` et `info.app.version=1.1.0` dans son `application.properties`, et passage de la `<version>` de son `pom.xml` à `1.1.0`. Aucune classe Java ni aucun endpoint métier n’est modifié.
3. **Construction du catalogue seul** : `cd catalogue-service && ./mvnw -B clean package` : BUILD SUCCESS en 10,4 s, 7 tests verts. Aucun autre service n’est compilé.
4. **Déploiement de sa nouvelle image seule** : `CATALOGUE_TAG=1.1 docker compose up -d --build --no-deps catalogue-service`. La commande construit l’image `catalogue-service:1.1` et recrée uniquement ce conteneur (option `--no-deps`) ; elle se termine en 7 s, et le catalogue redevient `healthy` 26 s après son lancement.
5. **Vérifications** :
   - `docker images` montre les deux tags `catalogue-service:1.0` et `catalogue-service:1.1` ;
   - `docker compose ps` et `docker inspect` : seul `catalogue-service` a un nouveau conteneur (démarré à 10:12:10). `commande-service` et `paiement-service` gardent le même identifiant de conteneur et la même heure de démarrage (10:09:46) : ils n’ont **pas** redémarré ;
   - `curl -s localhost:8081/actuator/info` renvoie `{"app":{"name":"catalogue-service","version":"1.1.0"}}` ;
   - environ une minute après le redémarrage du catalogue (délai d’Eureka), `POST /api/v1/commandes` via la Gateway renvoie **201** : la ligne de commande contient `"produitNom":"Clavier mecanique"` et `"prixUnitaire":79.9`, récupérés auprès du nouveau catalogue par OpenFeign ;
   - `GET /api/v1/produits` répond 200, avec exactement le même format JSON qu’avant la mise à jour.

![Déploiement de la nouvelle image du catalogue](captures/07-test-catalogue-deploiement.png)

*`docker compose ps` après le déploiement : `catalogue-service` tourne avec l’image `1.1` depuis 3 minutes, alors que Commande, Paiement et les autres services tournent toujours avec l’image `1.0` depuis 6 minutes. Les deux tags `1.0` et `1.1` de l’image du catalogue existent.*

![Version du catalogue et prise de commande](captures/08-test-catalogue-commande.png)

*`/actuator/info` du catalogue renvoie la version `1.1.0`, et la création d’une commande à travers la Gateway réussit (HTTP 201) avec le nom et le prix du produit fournis par le nouveau catalogue.*

**Conclusion du test** : grâce aux POM autonomes, le catalogue a changé de version, a été recompilé et redéployé seul, sans recompiler ni redémarrer Commande et Paiement, et sans casser la prise de commande. Seul point d’attention, déjà relevé à la section 7 : il faut attendre environ une minute après le redémarrage pour que les autres services retrouvent le catalogue par Eureka.

## 3. Organisation du code des services métier

Chaque service métier suit une **architecture en couches** (nous ne revendiquons pas une architecture hexagonale stricte) :

- **controller** : API REST versionnées (`/api/v1/produits`, `/api/v1/commandes`, `/api/v1/paiements`), validation des entrées avec `@Valid` ;
- **service** : logique métier, transactions (`@Transactional`) et logging ;
- **domain** : entités JPA (`Produit`, `Commande`, `LigneCommande`, `Paiement`) ;
- **repository** : accès aux données avec Spring Data JPA ;
- **dto** : objets échangés par l’API et mappers (l’entité n’est jamais exposée directement) ;
- **client** : clients OpenFeign vers les autres services (commande et paiement) ;
- **exception** : `ResourceNotFoundException` et un `@RestControllerAdvice` qui renvoie des erreurs JSON homogènes ;
- **config** : configuration OpenAPI (Swagger).

Ajouts par rapport au projet initial :
- **validation** (`spring-boot-starter-validation`) : par exemple, un produit doit avoir un nom et un prix positif, et une commande au moins une ligne. Une requête invalide renvoie une erreur **400** détaillée par champ ;
- **gestion des erreurs** : un produit inexistant renvoie désormais une **404** (au lieu d’une 500), une valeur d’énumération invalide (statut, mode de paiement) renvoie une **400**, et un service distant indisponible renvoie une **503** ;
- **tests unitaires** (JUnit 5 + Mockito) sur les trois services métier : calcul du montant d’une commande, reprise du montant lors d’un paiement, cas d’erreur. Ils s’exécutent sans base de données ni Eureka, grâce aux mocks.

## 4. Communication et configuration

- **Eureka (`discovery-service`)** : chaque service s’enregistre au démarrage sous son nom logique (`spring.application.name`). Le tableau de bord est accessible sur http://localhost:8761.
- **Gateway (`gateway-service`)** : point d’entrée unique sur le port 9000. Les routes `/api/v1/produits/**`, `/api/v1/commandes/**` et `/api/v1/paiements/**` sont redirigées vers `lb://catalogue-service`, `lb://commande-service` et `lb://paiement-service`.
- **Config Server (`config-service`)** : profil `native`, les fichiers sont lus dans `configurations/` à l’intérieur du JAR. Le fichier `application.properties` partagé contient la configuration commune à tous les services (URL d’Eureka, Actuator, JPA, Swagger), et un fichier par service contient sa configuration spécifique (niveaux de log). Les services le consomment avec `spring.config.import=optional:configserver:...`.
- **OpenFeign** : `commande-service` appelle `catalogue-service` pour obtenir le nom et le prix des produits, et `paiement-service` appelle `commande-service` pour obtenir le montant à payer.

![Tableau de bord Eureka : les 5 services enregistrés](captures/03-eureka.png)

*Tableau de bord Eureka : les cinq services clients sont enregistrés et `UP`.*

![Tests de l’API à travers la Gateway](captures/04-tests-api.png)

*Scénario de test à travers la Gateway (`scripts/test-api.sh`) : création d’un produit, d’une commande (nom et prix copiés via OpenFeign, montant calculé) et d’un paiement, puis erreurs 400 (validation) et 404 (produit inexistant).*

**Rôle des noms logiques (TD 9.5).** Les services ne s’appellent jamais par une adresse IP ou un port en dur, mais par leur nom logique (`catalogue-service`, `commande-service`…). Ce nom est résolu à chaque appel grâce à Eureka, qui connaît l’adresse réelle de chaque instance. Ainsi, un service peut changer d’adresse, redémarrer ou avoir plusieurs instances sans que les autres services ne soient modifiés. Le préfixe `lb://` de la Gateway et le `@FeignClient(name = ...)` répartissent en plus les requêtes entre les instances (load balancing).

## 5. Gestion des données

**Données partagées dans le projet initial (TD 10.1).** Les trois services utilisaient la même base `ecommerce`. Il n’y avait cependant pas de clé étrangère entre les tables de services différents : une ligne de commande stocke un `produitId`, et un paiement stocke un `commandeId`.

**Une base par service (TD 10.2 et 10.3).** Chaque service métier a désormais sa propre base PostgreSQL (`catalogue_db`, `commande_db`, `paiement_db`), dans son propre conteneur, avec son propre utilisateur. Chaque service ne connaît que l’URL de sa base : il lui est techniquement impossible de lire les tables d’un autre service.

**Accès aux données externes et choix de cohérence (TD 10.4).**
- Quand un service a besoin d’une donnée qui appartient à un autre, il passe par son **API** (OpenFeign), jamais par sa base.
- Lors de la création d’une commande, le nom et le prix du produit sont **copiés** dans la ligne de commande (`produitNom`, `prixUnitaire`). C’est voulu : une commande doit garder le prix payé au moment de l’achat, même si le prix du catalogue change ensuite. Cela évite aussi d’appeler le catalogue à chaque lecture d’une commande.
- De la même façon, le paiement copie le **montant** de la commande au moment du paiement.
- Il n’y a pas de transaction distribuée entre les services : la cohérence est **à terme** (eventual consistency). Par exemple, si un produit est supprimé du catalogue, les anciennes commandes gardent leur copie du nom et du prix. Pour aller plus loin, on pourrait utiliser des événements (Kafka, RabbitMQ) ou le pattern Saga pour mettre à jour automatiquement le statut d’une commande après un paiement.

## 6. Conteneurisation

### 6.1 Installation de Docker (TD 11)

Docker 29 et Docker Compose 2.40 sont installés (paquets Ubuntu). **Explication de `docker run hello-world`** : Docker cherche l’image `hello-world` en local. Comme elle n’existe pas, il la télécharge depuis Docker Hub, crée un conteneur à partir de cette image et l’exécute. Le conteneur affiche un message de confirmation, puis s’arrête, car son programme est terminé. Cela prouve que le client Docker, le moteur (daemon) et l’accès au registre fonctionnent.

### 6.2 Dockerfiles (TD 12)

Chaque service a un Dockerfile qui :
- part de l’image **`eclipse-temurin:21-jre`** (un JRE suffit pour exécuter un JAR, l’image est plus légère qu’avec un JDK) ;
- installe `curl` pour le healthcheck ;
- crée un utilisateur non root ;
- **copie le JAR** `target/<service>.jar` ;
- **expose le port** du service ;
- définit la **commande de lancement** `java -jar app.jar`, avec une limite mémoire.

**Pourquoi une image par service (TD 12.4).** Chaque image ne contient qu’un seul service et ses dépendances. On peut donc construire, versionner (tag `1.0`, `1.1`…), déployer, redémarrer ou multiplier un service sans toucher aux autres. Si toutes les applications étaient dans la même image, la moindre modification obligerait à reconstruire et redéployer l’ensemble, ce qui supprimerait le principal intérêt des microservices.

### 6.3 Construction des images (TD 13)

Le script `scripts/build-images.sh` compile chaque service séparément, dans son dossier (`./mvnw clean package`), puis lance `docker build -t <service>:1.0`.

Résultat de `docker images` (Docker 29, stockage containerd : la première colonne est l’espace disque décompressé, la seconde la taille compressée du contenu) :

| Image | Tag | Espace disque | Contenu compressé |
|---|---|---|---|
| `gateway-service` | `1.0` | 548 Mo | 158 Mo |
| `config-service` | `1.0` | 560 Mo | 164 Mo |
| `discovery-service` | `1.0` | 569 Mo | 169 Mo |
| `catalogue-service` | `1.0` | 612 Mo | 189 Mo |
| `commande-service` | `1.0` | 614 Mo | 190 Mo |
| `paiement-service` | `1.0` | 614 Mo | 190 Mo |
| *`eclipse-temurin` (image de base)* | `21-jre` | 462 Mo | 116 Mo |

Les tailles sont proches, car toutes les images reposent sur `eclipse-temurin:21-jre` (environ 460 Mo, plus `curl`). Ces couches communes ne sont stockées qu’une fois sur la machine. La différence entre les images vient uniquement du JAR : 48 Mo pour la Gateway, la plus légère (pas de JPA ni de pilote PostgreSQL), et environ 83 Mo pour les trois services métier (Spring Data JPA, Hibernate, PostgreSQL, OpenFeign). Toutes les images portent le même tag de version `1.0`.

![Résultat de docker images](captures/01-docker-images.png)

*Les six images construites, avec le tag `1.0`.*

### 6.4 Exécution individuelle des conteneurs (TD 14)

Le script `scripts/run-individual.sh` crée un réseau Docker (`univ-net-manual`) puis lance, dans l’ordre, Eureka, le Config Server, les trois bases, les trois services métier et la Gateway, avec les ports et variables d’environnement de chaque conteneur.

**Pourquoi `localhost` ne désigne pas un autre conteneur (TD 14.6).** Chaque conteneur a son propre espace réseau isolé. À l’intérieur d’un conteneur, `localhost` désigne **le conteneur lui-même**, pas la machine hôte ni les autres conteneurs. Si le service commande appelait `localhost:8081`, il chercherait le catalogue à l’intérieur de son propre conteneur, où il n’existe pas. Les conteneurs d’un même réseau Docker se joignent par leur **nom** (`catalogue-db`, `discovery-service`…), que le DNS interne de Docker traduit en adresse IP. C’est pourquoi les URL sont passées par variables d’environnement (`EUREKA_URL`, `DB_URL`, `CONFIG_SERVER_URL`) : `localhost` par défaut en local, noms des conteneurs dans Docker.

### 6.5 Docker Compose (TD 15)

Le fichier `docker-compose.yml` déclare les six services et les trois bases, sur un réseau commun `univ-net`. Chaque service est associé à son image (`image:`) et à son dossier de construction (`build:`), avec ses ports et ses variables d’environnement. `depends_on` avec `condition: service_healthy` garantit l’ordre de démarrage : Eureka, puis le Config Server, puis les bases, puis les services métier et la Gateway.

![Résultat de docker compose ps](captures/02-docker-compose-ps.png)

*`docker compose ps` : les neuf conteneurs sont `healthy`, avec leurs ports publiés.*

### 6.6 Persistance (TD 16)

Chaque base a un **volume nommé** (`catalogue-data`, `commande-data`, `paiement-data`) monté sur `/var/lib/postgresql/data`. Les données survivent donc à l’arrêt et à la suppression des conteneurs. Les identifiants sont passés par variables d’environnement, avec des valeurs par défaut surchargeables dans un fichier `.env` qui n’est pas versionné (voir `.env.example`).

**Test réalisé.** Un produit (« Clavier mecanique »), une commande (2 × 79,9 € = 159,8 €) et un paiement (`ACCEPTE`) ont été créés via la Gateway. Ensuite :
1. `docker compose down` : les 9 conteneurs et le réseau `univ-net` sont supprimés ;
2. `docker volume ls` : les volumes `univ-microservices_catalogue-data`, `univ-microservices_commande-data` et `univ-microservices_paiement-data` existent toujours ;
3. `docker compose up -d` : de nouveaux conteneurs sont créés ;
4. `GET /api/v1/produits`, `/commandes` et `/paiements` renvoient toujours le produit 1, la commande 1 et le paiement 1, identiques (mêmes identifiants et mêmes dates).

Les données sont stockées dans les volumes, et non dans les conteneurs : elles survivent à leur suppression.

![Persistance des données après docker compose down puis up](captures/05-persistance.png)

*Les mêmes produits sont présents avant `docker compose down` et après `docker compose up -d`.*

### 6.7 Healthchecks et supervision (TD 17)

- Spring Boot Actuator expose `/actuator/health` sur chaque service, avec le détail (base de données, espace disque, découverte…).
- Chaque conteneur a un healthcheck Docker (`curl /actuator/health` pour les services, `pg_isready` pour les bases).
- Le mode « self-preservation » d’Eureka est désactivé pour la démo, afin qu’un service arrêté disparaisse rapidement du tableau de bord.

**Observations lors de l’arrêt du catalogue** (`docker compose stop catalogue-service`) :
- **Eureka** : `CATALOGUE-SERVICE` disparaît de la liste en moins de 20 secondes. Les autres services restent `UP`.
- **OpenFeign** (`POST /api/v1/commandes`, qui appelle le catalogue) : réponse **503** avec le message « Service distant indisponible, veuillez reessayer plus tard ». Les autres routes de commande-service (`GET /api/v1/commandes`) continuent de répondre 200 : la panne ne se propage pas.
- **Gateway** (`GET /api/v1/produits`) : au premier appel, la Gateway avait encore l’ancienne adresse du catalogue en cache et a attendu en vain (`NoRouteToHostException` après environ 15 s). Aux appels suivants, elle ne trouve plus d’instance (`503 Unable to find instance for catalogue-service` dans ses logs), mais le client recevait d’abord une erreur **500**, car Spring Cloud Gateway Server MVC ne transforme pas cette exception en 503. Après l’ajout d’un gestionnaire d’erreurs dans la Gateway (`GatewayExceptionHandler`, voir section 7), le client reçoit bien **503** (« Service cible indisponible, veuillez reessayer plus tard »), en 10 ms environ.
- **Retour à la normale** (`docker compose start catalogue-service`) : le conteneur est `healthy` en 23 s, réapparaît dans Eureka, et la Gateway (200) comme OpenFeign (201) refonctionnent environ 65 s après le redémarrage, le temps que les caches des clients Eureka se rafraîchissent.

![Eureka après l’arrêt du catalogue](captures/06a-eureka-sans-catalogue.png)

*Après `docker compose stop catalogue-service`, le catalogue a disparu d’Eureka.*

![Réponse 503 de la Gateway](captures/06b-erreur-503-gateway.png)

*La Gateway renvoie 503 quand le catalogue est arrêté.*

![Réponse 503 de l’appel OpenFeign](captures/06c-erreur-503-feign.png)

*La création d’une commande renvoie 503 : l’appel OpenFeign de commande-service vers le catalogue échoue proprement.*

`docker compose logs -f` permet de suivre en direct les logs des 9 conteneurs, préfixés par leur nom : on y voit passer chaque requête (contrôleur, service, appels Feign).

### 6.8 Construction automatique et arrêt (TD 18)

Avec `build:` dans le `docker-compose.yml`, la commande `docker compose up -d --build` reconstruit automatiquement les images à partir des Dockerfiles (après la compilation de chaque service dans son dossier avec `./mvnw clean package`, ou avec `./scripts/build-images.sh`). `docker compose down` arrête et supprime les conteneurs et le réseau, mais **conserve les volumes** (il faudrait ajouter `-v` pour les supprimer).

## 7. Problèmes rencontrés et solutions

| Problème | Solution |
|---|---|
| Conflits d’auto-configuration dus au classpath partagé (Gateway chargée dans les services métier, transport Eureka) | Un `pom.xml` par service, avec uniquement ses dépendances. Les exclusions et les classes `EurekaTransportConfig` deviennent inutiles |
| Port 5432 déjà utilisé sur la machine par une autre base | Les bases du TP sont exposées sur les ports 5433, 5434 et 5435 de l’hôte |
| `localhost` ne fonctionne pas entre conteneurs | URL configurables par variables d’environnement et noms DNS Docker |
| Un service démarre avant Eureka ou sa base | `depends_on` avec `condition: service_healthy` et healthchecks |
| Produit inexistant renvoyant une erreur 500 | Exception métier `ResourceNotFoundException` renvoyant une 404 |
| Compilation très lente (34 min la première fois, puis plusieurs heures pour `build-images.sh`) et `javac` bloqué plusieurs minutes | Cause : l’antivirus du poste analyse chaque fichier ouvert (appels `fanotify`), notamment les centaines de JAR du dépôt Maven. Aucun problème dans le code : il suffit d’attendre. L’option `-o` (hors ligne) évite en plus d’interroger les dépôts distants une fois les dépendances téléchargées |
| `docker compose up --build` : délai dépassé en récupérant `eclipse-temurin:21-jre` (`failed to fetch anonymous token`) | Problème réseau passager vers Docker Hub. `docker pull eclipse-temurin:21-jre`, puis relance de la commande |
| Juste après le démarrage, la création de commande renvoie 503 (`Load balancer does not contain an instance for the service catalogue-service`) et la Gateway renvoie 500 | Chaque client Eureka ne rafraîchit sa liste de services que toutes les 30 s environ, et Spring Cloud LoadBalancer garde aussi un cache. Les services démarrant en même temps, ils ne se connaissent pas encore. Tout fonctionne environ 1 minute après le passage à `healthy` |
| La Gateway renvoie 500 (et non 503) quand un service est arrêté | Spring Cloud Gateway Server MVC laisse remonter l’exception interne (`HttpServerErrorException 503`), que Spring transforme en 500. Ajout d’une classe `GatewayExceptionHandler` (`@RestControllerAdvice`) dans gateway-service, qui renvoie 503 au même format JSON que les services métier. Aucun code métier modifié. Vérifié : 503 juste après le démarrage et pendant l’arrêt du catalogue |
| Le premier appel à la Gateway, juste après l’arrêt d’un service, reste sans réponse (15 s, puis plus de 30 s selon l’essai) | La Gateway a encore l’adresse de l’ancien conteneur en cache et attend la connexion TCP. Non corrigé : piste d’amélioration, un délai de connexion court dans la configuration du client HTTP de la Gateway |
| Aucune erreur de compilation ni de démarrage | Les versions reprises du projet initial (Spring Boot 4.1.2, Spring Cloud 2025.1.2, springdoc 3.0.0) fonctionnent avec Java 21. Le client Eureka utilise `RestClient` : la classe `EurekaTransportConfig` n’est plus nécessaire |

## 8. Conclusion

La migration a transformé un projet Maven unique, qui lançait six processus à partir du même code et d’une seule base de données, en six applications Spring Boot autonomes. Chacune a son propre `pom.xml`, son image Docker et, pour les services métier, sa propre base PostgreSQL. Le code métier du projet initial a été réutilisé sans être réécrit.

**Avantages constatés :**
- **Déploiement indépendant** : chaque service se compile, se construit et se redémarre seul, sans toucher aux autres.
- **Isolation des données** : chaque service ne peut accéder qu’à sa propre base, et les données survivent à la suppression des conteneurs grâce aux volumes.
- **Résistance aux pannes** : l’arrêt du catalogue n’a pas bloqué les autres services, qui ont continué à répondre et ont renvoyé une erreur 503 claire pour les appels qui en dépendaient.
- **Démarrage simple** : Docker Compose lance les neuf conteneurs dans le bon ordre avec une seule commande.

**Limites constatées :**
- **Plus de composants à gérer** : six JVM et trois bases de données tournent sur la même machine, ce qui consomme beaucoup plus de mémoire qu’une application unique.
- **Délais de découverte** : après un démarrage ou un redémarrage, il faut environ une minute pour que les caches d’Eureka se mettent à jour et que tous les services se trouvent.
- **Cohérence à terme** : sans transaction entre les services, les données ne sont cohérentes qu’à terme (d’où la copie du prix dans les commandes).
- **Gestion des erreurs réseau** : les pannes d’un service distant doivent être gérées explicitement, dans les services métier comme dans la Gateway.

## Annexe – Captures (TD 19.4)

Les captures sont intégrées dans les sections ci-dessus. Elles sont aussi disponibles dans le dossier [`docs/captures`](captures) :

| Fichier | Contenu |
|---|---|
| `01-docker-images.png` | Images Docker des six services (tag `1.0`) |
| `02-docker-compose-ps.png` | Les neuf conteneurs `healthy` |
| `03-eureka.png` | Tableau de bord Eureka avec les services enregistrés |
| `04-tests-api.png` | Tests de l’API à travers la Gateway |
| `05-persistance.png` | Données conservées après un redémarrage |
| `06a-eureka-sans-catalogue.png` | Catalogue arrêté, absent d’Eureka |
| `06b-erreur-503-gateway.png` | Réponse 503 de la Gateway |
| `06c-erreur-503-feign.png` | Réponse 503 de l’appel OpenFeign |
| `07-test-catalogue-deploiement.png` | Test pratique : catalogue redéployé en `1.1`, Commande et Paiement non redémarrés |
| `08-test-catalogue-commande.png` | Test pratique : version `1.1.0` et commande créée (201) |
