# Récapitulatif – Ce qui a été fait, point par point

## Checklist des étapes exécutées sur la machine (5 décembre 2026)

- [x] **6.2** Versions de Java, Maven (wrapper) et Git
- [x] **8.6** Compilation séparée de chaque module, et démarrage seul de chaque JAR
- [x] **9.1** Les 5 services clients sont `UP` dans Eureka
- [x] **9.5** API en direct (8081, 8082, 8083), puis via la Gateway (9000)
- [x] **11.1** `docker --version`, `docker info`
- [x] **11.2** `docker run hello-world`
- [x] **12.1** `./mvnw clean package` : 24 tests OK
- [x] **13** `./scripts/build-images.sh` et `docker images` : tailles dans le rapport, section 6.3
- [x] **14.1 à 14.5** `./scripts/run-individual.sh`, `docker ps`, `docker logs`, Eureka, API ; puis `./scripts/stop-individual.sh`
- [x] **15.1** `docker compose version`
- [x] **15.7** `docker compose up -d`, `ps`, Eureka (8761), Config (8888), Gateway (9000)
- [x] **16.4** Données conservées après `down` puis `up`
- [x] **17.3** Arrêt puis redémarrage du catalogue, observé dans Eureka
- [x] **17.4** Feign : 503 ✅ ; Gateway : 503 ✅ (après correction, voir le journal)
- [x] **17.5** `docker compose logs -f`
- [x] **18.2** `docker compose up -d --build`, puis validation
- [x] **18.3** `docker compose down`, puis les volumes sont toujours là
- [ ] **19.4** Captures d’écran (liste en annexe du rapport) : à faire par toi, l’application lancée
- [ ] **19.6** Répétition de la démo

---

Ce document explique simplement tout ce qui a été fait sur le projet, partie par partie de l’énoncé, et liste ce qui reste à faire. Il est complété au fur et à mesure (la section « Journal » en bas est remplie à chaque exécution sur la machine).

**Légende** : ✅ fait · 🖥️ à exécuter sur ta machine · 📸 capture à faire

---

## Étape 1 – Préparation (sans exécution)

Le code a été écrit dans un environnement qui n’avait **ni accès au dépôt Maven, ni Docker**. Rien n’a donc encore été compilé ni lancé. Seule la syntaxe Java a été vérifiée, ainsi que la validité du `docker-compose.yml` (`docker compose config`).

### Partie 6 – Préparation de l’environnement
- 🖥️ JDK 21 (Temurin), Docker 29 et Docker Compose 2.40 sont déjà installés sur ta machine.
- ✅ Le dépôt du prof a été cloné. Son historique Git est **conservé** : les deux commits du prof restent visibles, et la migration viendra par-dessus. C’est une trace de la démarche.
- ✅ Java passé de **27** (version du prof) à **21** (ta version).

### Partie 7 – Analyse de l’architecture initiale
- ✅ `docs/ANALYSE.md` : composants, dépendances partagées, accès aux données, appels entre services, limites du module partagé, **deux schémas** (avant/après, au format Mermaid, affichés automatiquement par GitHub) et le **tableau comparatif** (couplage, maintenance, scalabilité, déploiement).

### Partie 8 – Migration vers des microservices indépendants
- ✅ **POM parent** `pom.xml` : uniquement les versions et la liste des 6 modules.
- ✅ **6 modules**, chacun avec son `pom.xml`, sa classe principale, son `application.properties` et ses tests :

| Module | Classe principale | Port |
|---|---|---|
| `discovery-service` | `com.ecommerce.univ.discovery.DiscoveryApplication` | 8761 |
| `config-service` | `com.ecommerce.univ.config.ConfigApplication` | 8888 |
| `catalogue-service` | `com.ecommerce.univ.catalogue.CatalogueApplication` | 8081 |
| `commande-service` | `com.ecommerce.univ.commande.CommandeApplication` | 8082 |
| `paiement-service` | `com.ecommerce.univ.paiement.PaiementApplication` | 8083 |
| `gateway-service` | `com.ecommerce.univ.gateway.GatewayApplication` | 9000 |

- ✅ **Code métier déplacé sans réécriture** (avec `git mv`, Git voit des « renommages » et non des suppressions).
- ✅ **Supprimé** : l’ancien `src/`, les 6 lanceurs, les profils, les exclusions d’auto-configuration et les 4 classes `EurekaTransportConfig` (elles ne servaient qu’à contourner les conflits du classpath partagé).
- ✅ **Ajouté** :
  - validation des entrées (`@NotBlank`, `@Positive`…, et `@Valid` dans les contrôleurs) → erreur 400 détaillée ;
  - correction du bug du catalogue : produit introuvable → 404 au lieu de 500 ;
  - valeur invalide (statut, mode de paiement) → 400 au lieu de 500 ;
  - service distant arrêté → 503 avec un message clair ;
  - tests unitaires Mockito (5 pour le catalogue, 4 pour la commande, 3 pour le paiement), plus un test structurel par service.
- 🖥️ À vérifier : compilation (`./mvnw clean package`) et démarrage de chaque service.

### Partie 9 – Communication et configuration
- ✅ Eureka : `discovery-service`. Tous les autres services s’y enregistrent (le Config Server aussi).
- ✅ Gateway : routes `/api/v1/...` vers `lb://<nom-du-service>` (reprises du projet initial).
- ✅ Config Server **réellement utilisé** (il ne l’était pas dans le projet du prof) : configuration commune dans `config-service/src/main/resources/configurations/application.properties`, et un fichier par service.
- ✅ OpenFeign conservé : commande → catalogue, paiement → commande.
- 🖥️📸 À tester : appels directs (ports 8081-8083), puis à travers la Gateway (port 9000).

### Partie 10 – Gestion des données
- ✅ Une base PostgreSQL par service : `catalogue_db`, `commande_db`, `paiement_db`, chacune avec son utilisateur.
- ✅ Aucun service ne connaît la base d’un autre. Les données externes passent par les API (Feign).
- ✅ Choix de cohérence expliqués dans `docs/RAPPORT.md` (copie du prix et du nom dans la commande, cohérence à terme).

### Partie 11 – Installation de Docker
- 🖥️📸 `docker --version`, `docker info`, `docker run hello-world`. L’explication du résultat est dans le rapport.

### Partie 12 – Dockerfiles
- ✅ Un `Dockerfile` par service : image `eclipse-temurin:21-jre`, copie du JAR, port, commande de lancement, utilisateur non root, `curl` pour le healthcheck.
- ✅ Un `.dockerignore` par service (seul le JAR est envoyé à Docker, ce qui accélère le build).

### Partie 13 – Construction des images
- ✅ Script `scripts/build-images.sh` (compile tout, puis `docker build -t <service>:1.0`).
- 🖥️📸 À lancer, puis capture de `docker images`.

### Partie 14 – Exécution individuelle des conteneurs
- ✅ Script `scripts/run-individual.sh` : réseau `univ-net-manual`, puis les conteneurs un par un dans le bon ordre. `scripts/stop-individual.sh` pour tout arrêter.
- 🖥️📸 À lancer : `docker ps`, `docker logs`, Eureka.

### Partie 15 – Docker Compose
- ✅ `docker-compose.yml` : 6 services, 3 bases, réseau `univ-net`, `depends_on` + healthchecks, noms DNS Docker dans les URL.
- 🖥️📸 `docker compose up -d --build`, `docker compose ps`, tests sur les ports 8761, 8888 et 9000.

### Partie 16 – Persistance
- ✅ 3 volumes nommés. Identifiants par variables d’environnement (surchargeables avec `.env`, voir `.env.example`).
- ⚠️ Ports des bases sur ta machine : **5433, 5434, 5435**, parce que le 5432 est déjà utilisé par une autre base de données de la machine (un autre projet), à laquelle on ne touche pas.
- 🖥️📸 À prouver : créer un produit, redémarrer, vérifier qu’il est toujours là.

### Partie 17 – Healthchecks et supervision
- ✅ Actuator `/actuator/health` (avec détails) sur tous les services et healthchecks Docker.
- ✅ Eureka retire vite un service arrêté (réglage pour la démo).
- 🖥️📸 À tester : arrêter un service, observer Eureka, appeler la Gateway et Feign, puis le redémarrer.

### Partie 18 – Construction automatique et arrêt
- ✅ `build:` présent dans le compose, à côté de `image:`.
- 🖥️ `docker compose up -d --build` puis `docker compose down` (sans `-v` : les données restent).

### Partie 19 – Livrables
| Livrable | État |
|---|---|
| 1. Code des 6 applications + pom.xml + configurations | ✅ (à compiler) |
| 2. Dockerfiles + docker-compose.yml | ✅ |
| 3. Schémas avant/après + tableau comparatif | ✅ `docs/ANALYSE.md` |
| 4. Captures | 📸 liste en annexe de `docs/RAPPORT.md` |
| 5. Rapport | ✅ brouillon `docs/RAPPORT.md` (sections « À compléter ») |
| 6. Démonstration | 🖥️ voir « Préparer la démo » ci-dessous |

---

## Préparer la démo (TD 19.6)

1. **Démarrage** : `./mvnw clean package` puis `docker compose up -d --build`, attendre `docker compose ps` (tout est `healthy`), et montrer Eureka.
2. **Test** : `./scripts/test-api.sh` (produit → commande → paiement, via la Gateway).
3. **Arrêt d’un service** : `docker compose stop catalogue-service`. Il disparaît d’Eureka, et `curl localhost:9000/api/v1/produits` échoue.
4. **Redéploiement indépendant** : modifier une ligne du catalogue (par exemple un message de log), puis `./mvnw -pl catalogue-service -am clean package` et `docker compose up -d --build --no-deps catalogue-service`. **Seul** le catalogue est reconstruit et redémarré, les autres conteneurs ne bougent pas.

---

## Journal

*Chaque action importante faite sur la machine est ajoutée ici : date, commande, résultat, erreur éventuelle et correction.*

| Date | Action | Résultat |
|---|---|---|
| 2026-12-04 | Préparation du code, de Docker et de la documentation (aucune exécution) | Code prêt, à compiler |
| 2026-12-05 | TD 6.2 / 11.1 / 15.1 : `java -version`, `./mvnw -version`, `git --version`, `docker --version`, `docker compose version` | OK : Temurin 21.0.11, Maven 3.10.0 (wrapper), Git 2.43.0, Docker 29.1.3, Compose 2.40.3 |
| 2026-12-05 | Premier `./mvnw -B clean package` | Très lent : téléchargement des dépendances, puis `javac` bloqué plusieurs minutes sur `config-service`. Cause : l’antivirus Bitdefender (`bdsecd`) analyse chaque fichier ouvert (appel `fanotify`). Aucun problème dans le code ; on attend la fin de l’analyse |
| 2026-12-05 | TD 12.1 : fin du `./mvnw -B clean package` | **BUILD SUCCESS** sans aucune correction : 6 modules, 24 tests OK (discovery 2, config 2, catalogue 7, commande 6, paiement 5, gateway 2). Durée ≈ 34 min (premier téléchargement + antivirus). JAR : 48 à 83 Mo. Seuls avertissements : agent Java chargé par Mockito (sans conséquence) |
| 2026-12-05 | Premier `docker compose up -d --build` | Échec réseau passager : délai dépassé vers `auth.docker.io` (IPv6) en récupérant `eclipse-temurin:21-jre`. Contournement : `docker pull eclipse-temurin:21-jre`, puis relance. Aucun fichier modifié |
| 2026-12-05 | TD 15.7 : second `docker compose up -d --build` | OK : 6 images construites, 9 conteneurs `healthy` en moins d’une minute |
| 2026-12-05 | TD 9.1 : Eureka (API `/eureka/apps`) | 5 services `UP` (config, catalogue, commande, paiement, gateway). Client Eureka sur `RestClient` : `EurekaTransportConfig` inutile |
| 2026-12-05 | Config Server : `GET :8888/catalogue-service/default` + logs | Configuration servie (commune + catalogue) ; les services logguent `Fetching config from server at : http://config-service:8888` |
| 2026-12-05 | TD 9.5 : `GET` en direct sur 8081, 8082, 8083 | 200 (listes vides) |
| 2026-12-05 | TD 9.5 : `./scripts/test-api.sh` via la Gateway (30 s après le démarrage) | Produit 201, 400 et 404 OK. **Commande et paiement 503** : `Load balancer does not contain an instance for the service catalogue-service` (le cache Eureka de commande-service ne contenait pas encore le catalogue) |
| 2026-12-05 | Même scénario relancé ~15 s plus tard | Commande 201 (159,8 €, nom/prix copiés via Feign), paiement 201 `ACCEPTE`. Simple délai de rafraîchissement du cache Eureka après le démarrage ; aucun code modifié |
| 2026-12-05 | TD 18.3 : `docker compose down` (sans `-v`) puis `docker volume ls` | Conteneurs et réseau supprimés ; les 3 volumes `univ-microservices_*-data` sont conservés |
| 2026-12-05 | TD 16.4 : `docker compose up -d` puis `GET` produits, commandes, paiements | Produit 1, commande 1 (159,8 €) et paiement 1 (`ACCEPTE`) toujours présents : persistance OK |
| 2026-12-05 | TD 17.3 : `docker compose stop catalogue-service` | Le catalogue disparaît d’Eureka en moins de 20 s |
| 2026-12-05 | TD 17.4 : Feign avec le catalogue arrêté (`POST /api/v1/commandes`) | **503** « Service distant indisponible… » ; `GET /api/v1/commandes` reste à 200 |
| 2026-12-05 | TD 17.4 : Gateway avec le catalogue arrêté (`GET /api/v1/produits`) | 1er appel : pas de réponse en 15 s (`NoRouteToHostException`, ancienne adresse en cache). Appels suivants : **500** côté client (en interne : `503 Unable to find instance for catalogue-service`). Écart avec le 503 attendu, non corrigé (en attente de décision) |
| 2026-12-05 | TD 17.3 : `docker compose start catalogue-service` | `healthy` en 23 s, de retour dans Eureka ; Gateway (200) et Feign (201) OK après 65 s |
| 2026-12-05 | TD 17.5 : `docker compose logs -f` | Logs des 9 conteneurs agrégés et préfixés, requêtes visibles en direct |
| 2026-12-05 | TD 18.2 : `docker compose up -d --build` | Reconstruction en 34 s (couches en cache), 9 conteneurs `healthy`. Gateway : 500 sur les 3 routes pendant ~1 min (`No servers available`, cache Eureka/LoadBalancer pas encore rempli), puis 200 partout |
| 2026-12-05 | TD 13 : `./scripts/build-images.sh` puis `docker images` | OK : BUILD SUCCESS (24 tests), 6 images `<service>:1.0`. Tailles (disque / compressé) : gateway 548/158 Mo, config 560/164, discovery 569/169, catalogue 612/189, commande 614/190, paiement 614/190 ; base `eclipse-temurin:21-jre` 462/116 Mo, partagée. Durée anormale : 4 h 38 (antivirus, et peut-être mise en veille du PC) |
| 2026-12-05 | TD 14.1-14.2 : `docker compose down`, puis `./scripts/run-individual.sh` | OK en 406 s : réseau `univ-net-manual` et 9 conteneurs lancés un par un ; chaque service passe `UP` |
| 2026-12-05 | TD 14.3-14.5 : `docker ps`, `docker logs catalogue-service`, Eureka, API | Logs : configuration chargée depuis `config-service:8888`, démarrage en 37 s, enregistrement Eureka. 5 services `UP`. Via la Gateway : produit, commande (76,5 €) et paiement en 201 |
| 2026-12-05 | `./scripts/stop-individual.sh` | 9 conteneurs et réseau supprimés ; volumes `*-data-manual` et `univ-microservices_*` conservés |
| 2026-12-05 | TD 11.2 : `docker run --rm hello-world` et `docker info` | « Hello from Docker! » : image téléchargée depuis Docker Hub, conteneur exécuté puis arrêté. `docker info` : serveur 29.1.3, stockage containerd (overlayfs), 12 CPU, 15 Go de RAM |
| 2026-12-05 | TD 8.6 : `./mvnw -B -o -pl <service> -am clean package` pour chacun des 6 services | 6 × BUILD SUCCESS, en 2 à 4 min chacun ; mêmes tests verts |
| 2026-12-05 | TD 8.6 : chaque JAR lancé seul avec `java -jar` (seules les 3 bases tournent, sans Eureka ni Config Server ni autres services) | Les 6 démarrent en 3,5 à 7,8 s et répondent `UP` sur `/actuator/health` ; processus arrêtés ensuite, bases stoppées |
| 2026-12-05 | `docs/RAPPORT.md` : sections « À compléter » remplies (6.3, 6.4, 6.6, 6.7, 6.8, 7, conclusion proposée) | Uniquement avec les résultats observés ci-dessus |
| 2026-12-05 | Décisions de Sofiane : signature désactivée pour ce dépôt seulement (`git config commit.gpgsign false`, `tag.gpgsign false`), car la config globale signait avec la clé SSH du travail ; corriger le 500 de la Gateway ; garder le délai Eureka (comportement normal, documenté) | — |
| 2026-12-05 | Commits locaux : migration en 6 modules, validation et erreurs, configuration, conteneurisation | 4 commits au-dessus des 2 commits du prof (historique non réécrit) |
| 2026-12-05 | **Correction** : ajout de `gateway-service/src/main/java/com/ecommerce/univ/gateway/exception/GatewayExceptionHandler.java` | Pourquoi : la Gateway renvoyait 500 au lieu de 503 quand un service est indisponible (TD 17.4). `HttpServerErrorException` renvoie son propre code (503), `ResourceAccessException` renvoie 503. Aucun code métier touché |
| 2026-12-05 | `./mvnw -B -o -pl gateway-service -am clean package`, puis `docker compose up -d --build` | BUILD SUCCESS (392 s, antivirus) ; 9 conteneurs `healthy` |
| 2026-12-05 | Nouveau test 17.4 | Juste après le démarrage : 503. Catalogue arrêté : 1er appel sans réponse en 30 s (ancienne adresse en cache), puis **503 en 10 ms**. Feign : 503. Après `start` : 200 partout en 19 s |
| 2026-12-05 | Commits : correction de la Gateway, puis documentation | 6 commits au total au-dessus des 2 du prof |
| 2026-12-06 | `git push -u origin main` (lancé par Sofiane dans son terminal, avec son token perso) | OK : 8 commits sur `LeGitDuPeuple/tp1-microservices` ; `main` suit `origin/main` |
| 2026-12-06 | Retrait des ajouts non demandés : `docs/RAPPORT.md` (paragraphes « Résultat observé » des sections 6.4 et 6.8, conclusion remise en « À compléter ») et `docs/RECAPITULATIF.md` (avertissement sur la démo) | Pourquoi : rester strictement dans le périmètre demandé |
| 2026-12-15 | **Correction « POM autonomes »** (retour du prof : le projet était multi-modules) : suppression du POM parent et du Maven Wrapper de la racine ; chaque service a son `pom.xml` autonome (parent externe `spring-boot-starter-parent`, import du BOM Spring Cloud) et son wrapper. Test pratique de la fiche : catalogue passé en 1.1.0 et redéployé seul | 6 × BUILD SUCCESS chacun dans son dossier, 24 tests verts ; 9 conteneurs `healthy`, `test-api.sh` OK. `CATALOGUE_TAG=1.1 docker compose up -d --build --no-deps catalogue-service` : seul le catalogue a redémarré, `/actuator/info` = 1.1.0, commande créée en 201. Détails dans la section 2.1 du rapport |
