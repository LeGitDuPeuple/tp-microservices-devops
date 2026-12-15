# Univ – Application e-commerce en microservices

Migration de l’application e-commerce [slamalotfi/univ](https://github.com/slamalotfi/univ) (un seul projet Maven pour six processus Spring Boot, une seule base) vers **six applications Spring Boot autonomes**, conteneurisées avec Docker et orchestrées avec Docker Compose.

TD N°1 – Techniques de conteneurisation et microservices (Master).

## Rendu du TP

| Livrable | Où le trouver |
|---|---|
| Partie théorique (questions de cours) | [docs/PARTIE-THEORIQUE.md](docs/PARTIE-THEORIQUE.md) |
| Rapport de la partie pratique | [docs/RAPPORT.md](docs/RAPPORT.md) |
| Schémas avant/après et tableau comparatif | [docs/ANALYSE.md](docs/ANALYSE.md) |
| Captures | [docs/captures](docs/captures) (intégrées au rapport) |
| Code des six services, Dockerfiles et `docker-compose.yml` | Ce dépôt |

**TD2 – Kubernetes avec Minikube**

| Livrable | Où le trouver |
|---|---|
| Manifests (Deployment, Service, Ingress, ConfigMap, Secret, PVC) | [k8s/](k8s) |
| Schéma de l’architecture Kubernetes et comparaison Compose / Kubernetes | [docs/TD2-ARCHITECTURE.md](docs/TD2-ARCHITECTURE.md) |
| Compte rendu (commandes, difficultés, solutions) | [docs/TD2-COMPTE-RENDU.md](docs/TD2-COMPTE-RENDU.md) |
| Réponses aux questions | [docs/TD2-QUESTIONS.md](docs/TD2-QUESTIONS.md) |
| Captures | [docs/captures-td2](docs/captures-td2) |

## Architecture

| Service | Rôle | Port | Base de données |
|---|---|---|---|
| `discovery-service` | Annuaire Eureka | 8761 | – |
| `config-service` | Configuration centralisée (Spring Cloud Config, profil `native`) | 8888 | – |
| `gateway-service` | Point d’entrée unique (Spring Cloud Gateway Server MVC) | 9000 | – |
| `catalogue-service` | Produits | 8081 | `catalogue_db` (hôte : 5433) |
| `commande-service` | Commandes (appelle le catalogue via OpenFeign) | 8082 | `commande_db` (hôte : 5434) |
| `paiement-service` | Paiements (appelle les commandes via OpenFeign) | 8083 | `paiement_db` (hôte : 5435) |

Schémas avant/après, analyse et tableau comparatif : [docs/ANALYSE.md](docs/ANALYSE.md).

## Prérequis

- JDK 21
- Docker et Docker Compose v2

## Démarrage rapide (Docker Compose)

```bash
./scripts/build-images.sh       # compile chaque service séparément et construit les 6 images
docker compose up -d --build    # construit les images et démarre tout
docker compose ps               # attendre que tout soit "healthy"
./scripts/test-api.sh           # produit -> commande -> paiement via la Gateway
```

- Eureka : http://localhost:8761
- Config Server : http://localhost:8888/catalogue-service/default
- API via la Gateway : http://localhost:9000/api/v1/produits, `/api/v1/commandes`, `/api/v1/paiements`
- Swagger d’un service : http://localhost:8081/swagger-ui.html

Arrêt sans perte de données : `docker compose down`.

## Démarrage sur Kubernetes (TD2, Minikube)

```bash
./scripts/build-images.sh       # construit les 6 images :1.0
./scripts/k8s-start.sh          # cluster Minikube (driver Docker) + addons dashboard, ingress, metrics-server
./scripts/k8s-load-images.sh    # copie les images dans Minikube
./scripts/k8s-deploy.sh         # kubectl apply -f k8s/ et attente des Deployments
./scripts/k8s-test.sh           # tests des 3 routes via la Gateway
./scripts/k8s-clean.sh          # supprime les ressources (en gardant les PVC) et arrête Minikube
```

## Autres modes de lancement

- **Images une par une** (TD 13) : `./scripts/build-images.sh`
- **Conteneurs un par un, sans Compose** (TD 14) : `./scripts/run-individual.sh`, puis `./scripts/stop-individual.sh`
- **Depuis IntelliJ** : démarrer les trois bases avec `docker compose up -d catalogue-db commande-db paiement-db`, puis lancer les classes `*Application` dans l’ordre : discovery, config, catalogue, commande, paiement, gateway. Les valeurs par défaut pointent vers `localhost`.
- **Un seul service** : `cd catalogue-service && ./mvnw clean package`, puis, depuis la racine, `docker compose up -d --build --no-deps catalogue-service`

## Structure

Chaque service est un **projet Maven autonome** : son propre `pom.xml` (sans POM parent interne commun, avec import du BOM Spring Cloud), son Maven Wrapper (`mvnw`), son JAR et son image Docker. Il n’y a pas de `pom.xml` à la racine.

```
discovery-service/         Eureka Server
config-service/            Config Server (+ configurations/ servies aux autres)
catalogue-service/         \
commande-service/           > controller, service, domain, repository, dto, client, exception, config
paiement-service/          /
gateway-service/           Routes lb:// vers les services
docker-compose.yml         6 services + 3 PostgreSQL + volumes + healthchecks
scripts/                   build-images, run-individual, stop-individual, test-api
docs/                      ANALYSE.md, RAPPORT.md, RECAPITULATIF.md
```
