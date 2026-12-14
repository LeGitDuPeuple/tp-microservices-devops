# TD2 – Architecture Kubernetes

## Phase 1 – Vérification de l’architecture issue du TD1

| Application | `pom.xml` propre | Configuration | Image Docker |
|---|---|---|---|
| `discovery-service` | ✅ | `application.properties` (port 8761) | `discovery-service:1.0` |
| `config-service` | ✅ | `application.properties` + `configurations/` (port 8888) | `config-service:1.0` |
| `catalogue-service` | ✅ | `application.properties` + configuration centralisée (port 8081) | `catalogue-service:1.0` |
| `commande-service` | ✅ | `application.properties` + configuration centralisée (port 8082) | `commande-service:1.0` |
| `paiement-service` | ✅ | `application.properties` + configuration centralisée (port 8083) | `paiement-service:1.0` |
| `gateway-service` | ✅ | `application.properties` (routes) + configuration centralisée (port 9000) | `gateway-service:1.0` |

Dès le TD1, les adresses d’Eureka, du Config Server et des bases sont lues dans des variables d’environnement (`EUREKA_URL`, `CONFIG_SERVER_URL`, `DB_URL`, `DB_USER`, `DB_PASSWORD`). Les mêmes images fonctionnent donc dans Kubernetes **sans modifier le code** : seules les valeurs changent, et elles sont fournies par une ConfigMap et un Secret.

## Schéma de l’architecture dans Kubernetes

```mermaid
flowchart TB
    client([Client HTTP]) --> ingress

    subgraph minikube["Cluster Minikube (1 nœud, driver Docker)"]
        ingress["Ingress ecommerce-ingress<br/>(contrôleur NGINX)<br/>host : ecommerce.local"]
        np["Service NodePort<br/>gateway-nodeport :30900<br/>(test temporaire)"]

        subgraph infra["Infrastructure"]
            dsvc["Service discovery-service<br/>ClusterIP :8761"] --> dpod["Pod discovery-service<br/>(Eureka)"]
            csvc["Service config-service<br/>ClusterIP :8888"] --> cpod["Pod config-service<br/>(Config Server)"]
        end

        gsvc["Service gateway-service<br/>ClusterIP :9000"] --> gpod["Pod gateway-service"]

        subgraph metier["Services métier"]
            catsvc["Service catalogue-service<br/>ClusterIP :8081"] --> catpod["Pod(s) catalogue-service"]
            comsvc["Service commande-service<br/>ClusterIP :8082"] --> compod["Pod commande-service"]
            paisvc["Service paiement-service<br/>ClusterIP :8083"] --> paipod["Pod paiement-service"]
        end

        subgraph data["Données"]
            catdb["Service catalogue-db :5432<br/>Pod PostgreSQL + PVC catalogue-db-pvc"]
            comdb["Service commande-db :5432<br/>Pod PostgreSQL + PVC commande-db-pvc"]
            paidb["Service paiement-db :5432<br/>Pod PostgreSQL + PVC paiement-db-pvc"]
        end

        cfg[["ConfigMap ecommerce-config<br/>Secret db-credentials"]]
    end

    ingress --> gsvc
    np --> gpod
    gpod -- "lb:// via Eureka" --> catpod & compod & paipod
    compod -- "OpenFeign" --> catpod
    paipod -- "OpenFeign" --> compod
    catpod --> catdb
    compod --> comdb
    paipod --> paidb
    catpod & compod & paipod & gpod & cpod -. "enregistrement" .-> dsvc
    catpod & compod & paipod & gpod -. "configuration" .-> csvc
    cfg -. "variables d’environnement" .-> catpod & compod & paipod & gpod
```

**Lecture du schéma :**
- Chaque microservice est un **Deployment** (qui crée et surveille ses Pods) accompagné d’un **Service ClusterIP** qui lui donne un nom DNS stable dans le cluster (`discovery-service`, `catalogue-service`…).
- Les trois bases PostgreSQL ont chacune leur Deployment, leur Service interne et leur **PersistentVolumeClaim** : la séparation des données du TD1 est conservée.
- Les paramètres non sensibles (URL d’Eureka, du Config Server et JDBC) viennent de la **ConfigMap** `ecommerce-config`, et les mots de passe du **Secret** `db-credentials`.
- Seule la Gateway est accessible depuis l’extérieur : par l’**Ingress** (solution finale) ou par le Service **NodePort** (test temporaire). Les services métier et les bases restent internes au cluster.

## Comparaison Docker Compose (TD1) / Kubernetes (TD2)

| Critère | Docker Compose (TD1) | Kubernetes avec Minikube (TD2) |
|---|---|---|
| **Description** | Un seul fichier `docker-compose.yml` | Un fichier par ressource dans `k8s/` (Deployment, Service, ConfigMap, Secret, PVC, Ingress) |
| **Unité de déploiement** | Le conteneur | Le Pod, géré par un Deployment |
| **Ordre de démarrage** | `depends_on` avec `condition: service_healthy` | Pas d’ordre garanti : init containers qui attendent les dépendances, et probes de disponibilité |
| **Découverte réseau** | DNS du réseau Docker (nom du service Compose) | DNS des Services Kubernetes (adresse stable devant des Pods éphémères) |
| **Santé** | `healthcheck` (signale l’état, ne relance pas le conteneur) | Probes `startup`, `readiness` (reçoit du trafic ou non) et `liveness` (redémarrage automatique) |
| **Auto-réparation** | `restart: unless-stopped` sur la même machine | Le Deployment recrée tout Pod supprimé ou en échec, et le replacerait sur un autre nœud dans un cluster multi-nœuds |
| **Montée en charge** | Manuelle, et limitée par les ports publiés sur l’hôte | `kubectl scale` : le Service répartit automatiquement les requêtes entre les réplicas |
| **Configuration et secrets** | Variables d’environnement et fichier `.env` | ConfigMap et Secret, objets dédiés et versionnables séparément |
| **Persistance** | Volumes nommés Docker | PersistentVolumeClaim, liés à une StorageClass |
| **Exposition** | Ports publiés sur l’hôte (`ports:`) | Services ClusterIP internes ; NodePort ou Ingress pour l’extérieur |
| **Mises à jour** | Recréation des conteneurs | Rolling update et retour arrière (`kubectl rollout undo`) |
| **Complexité** | Simple : idéal pour le développement local | Plus de concepts et de fichiers, mais proche d’un environnement de production |

**Conclusion de la comparaison.** Docker Compose suffit pour lancer et tester toute l’application sur un poste de développement. Kubernetes ajoute ce qui manque pour la production : il maintient en permanence l’état souhaité (nombre de Pods, redémarrage, remplacement), sépare clairement configuration, secrets et stockage, et permet la montée en charge et les mises à jour sans interruption. Sur Minikube, ces mécanismes restent limités par l’unique nœud du cluster.
