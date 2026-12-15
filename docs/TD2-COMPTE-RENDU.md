# TD2 – Compte rendu : déploiement Kubernetes avec Minikube

**Sofiane SAHRAOUI**

Déploiement sur un cluster Minikube local de l’architecture microservices issue du TD1 (six services Spring Boot et trois bases PostgreSQL), **sans modifier le code métier**.

- Schéma de l’architecture Kubernetes et comparaison avec Docker Compose : [TD2-ARCHITECTURE.md](TD2-ARCHITECTURE.md)
- Réponses aux questions : [TD2-QUESTIONS.md](TD2-QUESTIONS.md)
- Manifests : dossier [`k8s/`](../k8s)

## Environnement

- Windows 11 avec WSL 2 (Ubuntu), 11 Go de mémoire alloués à WSL (fichier `.wslconfig`)
- Docker Desktop 27 (moteur WSL 2), Minikube 1.39.0, kubectl 1.37.4, JDK 21
- Minikube : driver Docker, 7 Go de mémoire et 4 CPU (6 JVM + 3 PostgreSQL ne tiennent pas dans les 2 Go par défaut)

## Organisation du dossier `k8s/`

Les fichiers sont numérotés pour être lisibles dans l’ordre logique de déploiement :

| Fichiers | Ressources |
|---|---|
| `01-configmap.yaml` | ConfigMap `ecommerce-config` : URL d’Eureka, du Config Server et JDBC, noms des bases et des utilisateurs |
| `02-secret.yaml` | Secret `db-credentials` : mots de passe des bases (valeurs d’exemple, pas d’identifiants réels) |
| `03-*-db-pvc.yaml` | 3 PersistentVolumeClaim de 1 Gi |
| `04-*-db-deployment.yaml`, `05-*-db-service.yaml` | 3 PostgreSQL 16 (Deployment + Service ClusterIP) |
| `10-` à `30-*-deployment.yaml` et `*-service.yaml` | Les 6 microservices : un Deployment et un Service ClusterIP chacun |
| `40-gateway-nodeport.yaml` | Service NodePort temporaire vers la Gateway (port 30900) |
| `41-ingress.yaml` | Ingress `ecommerce-ingress` (hôte `ecommerce.local`) vers `gateway-service:9000` |

**Choix techniques :**
- **`imagePullPolicy: Never`** : les images sont chargées localement dans Minikube (`minikube image load`), Kubernetes ne doit pas chercher à les télécharger.
- **Probes** : Spring Boot Actuator expose `/actuator/health/liveness` et `/actuator/health/readiness` (activés par `MANAGEMENT_ENDPOINT_HEALTH_PROBES_ENABLED=true`). Une `startupProbe` laisse jusqu’à 3 minutes à la JVM pour démarrer avant que la `livenessProbe` ne puisse redémarrer le conteneur.
- **Init containers** (`busybox`) : Kubernetes n’a pas d’équivalent à `depends_on`. Chaque service attend donc qu’Eureka, le Config Server et sa base répondent réellement avant de démarrer.
- **`SPRING_PROFILES_ACTIVE`** : `kubernetes` pour tous les services, et `native,kubernetes` pour le Config Server, qui a besoin du profil `native` pour lire ses fichiers de configuration.
- **Ressources** : chaque microservice demande 448 Mi de mémoire (limite 768 Mi), avec la JVM limitée à 384 Mo (`JAVA_OPTS`).
- **PostgreSQL** : stratégie `Recreate` (un volume `ReadWriteOnce` ne peut pas être monté par deux Pods à la fois) et `PGDATA` dans un sous-dossier du volume.

## Commandes utilisées et résultats, phase par phase

### Phase 2 – Préparation de l’environnement
```
docker --version
minikube version
kubectl version --client
./scripts/build-images.sh        # images :1.0 reconstruites sur ce PC
```
Résultat : Docker 27.0.3, Minikube 1.39.0, kubectl 1.37.4, OpenJDK 21.0.13 ; WSL voit 16 CPU et 11 Gio de mémoire. `./scripts/build-images.sh` : `BUILD SUCCESS`, tous les tests Maven passent (929 dépendances téléchargées), 6 images construites en 1 min 19 s :

| Image | Taille |
|---|---|
| `discovery-service:1.0` | 379 Mo |
| `config-service:1.0` | 374 Mo |
| `catalogue-service:1.0` | 402 Mo |
| `commande-service:1.0` | 403 Mo |
| `paiement-service:1.0` | 403 Mo |
| `gateway-service:1.0` | 368 Mo |

### Phase 3 – Création du cluster
```
./scripts/k8s-start.sh           # minikube start --driver=docker --memory=7g --cpus=4 + addons
kubectl get nodes
kubectl get pods -A
```
Résultat : le premier `minikube start` a échoué (`certificate apiserver-kubelet-client not signed by CA certificate ca`) : un volume Docker `minikube` datant de mai 2026, reste d’une ancienne installation, contenait encore les certificats et l’etcd d’un ancien cluster. Après `minikube delete`, le cluster a été créé en 1 min 14 s : nœud `minikube` `Ready`, Kubernetes v1.37.0, runtime containerd 2.3.4, IP 192.168.49.2. Pods système `Running` : etcd, kube-apiserver, kube-controller-manager, kube-scheduler, kube-proxy, coredns, kindnet, storage-provisioner. Addons activés : `dashboard`, `metrics-server`, `ingress` (contrôleur ingress-nginx v1.15.1), plus `storage-provisioner` et `default-storageclass` (activés par défaut).

### Phase 4 – Dashboard
```
minikube dashboard
```
Résultat : le Dashboard s’ouvre dans le navigateur ; capture de l’état initial du cluster, avant tout déploiement.

![Dashboard Minikube avant le déploiement](captures-td2/01-dashboard-initial.png)

*Dashboard avant le déploiement (tous les namespaces) : seuls les composants du cluster tournent (5 déploiements, 12 Pods `Running`, 2 Jobs terminés).*

### Phase 5 – Images dans Minikube
```
./scripts/k8s-load-images.sh     # minikube image load <service>:1.0 (x6)
minikube image ls | grep service
```
Résultat : les 6 images ont été chargées en 3 min 32 s. `minikube image ls` les liste sous les noms `docker.io/library/<service>:1.0` (discovery, config, catalogue, commande, paiement, gateway).

### Phases 6 à 9 – Déploiement et validation
```
./scripts/k8s-deploy.sh          # kubectl apply -f k8s/ puis kubectl wait --for=condition=Available
kubectl get deployments
kubectl get pods
kubectl get svc
kubectl get pvc
kubectl get storageclass
kubectl get secrets
kubectl get configmaps
kubectl get events --sort-by=.metadata.creationTimestamp
```
Résultat : `kubectl apply -f k8s/` crée les 25 ressources ; le script se termine en **54 s**, les 9 Deployments sont `Available` et les 9 Pods `1/1 Running`, **0 redémarrage**. Eureka est prêt en 16 s ; pendant ce temps, les autres Pods restent en `Init:0/1` (init containers en attente).
- Services : 9 ClusterIP (3 bases sur 5432, discovery 8761, config 8888, catalogue 8081, commande 8082, paiement 8083, gateway 9000) et `gateway-nodeport` (`9000:30900/TCP`).
- PVC : `catalogue-db-pvc`, `commande-db-pvc` et `paiement-db-pvc` à l’état `Bound`, 1Gi, RWO, StorageClass `standard (default)` (provisionneur `k8s.io/minikube-hostpath`, `reclaimPolicy: Delete`).
- Secret `db-credentials` (Opaque, 3 clés), ConfigMap `ecommerce-config` (14 clés), Ingress `ecommerce-ingress` (classe nginx, hôte `ecommerce.local`, adresse 192.168.49.2).
- Événements `Warning` observés, tous passagers : `FailedScheduling ... unbound immediate PersistentVolumeClaims` (PVC pas encore provisionné à la seconde près) et `Startup probe failed ... connection refused` pendant le démarrage des JVM, ce qui est précisément le rôle de la `startupProbe`.
- Probes : `/actuator/health/liveness` et `/actuator/health/readiness` renvoient **200** sur les 6 microservices (vérifié avec `kubectl exec ... curl`), aucune modification nécessaire.
- Consommation (`kubectl top`, juste après le démarrage) : 266 à 358 Mi par microservice (limite 768 Mi), 46 Mi par PostgreSQL, 3,5 Gi pour l’ensemble du nœud ; aucun `OOMKilled` ni `Pending`.

![Résultat de kubectl get pods](captures-td2/02-pods-ready.png)

*`kubectl get pods` : les 9 Pods sont `1/1 Running`, sans redémarrage.*

![Résultat de kubectl get svc](captures-td2/03-services.png)

*`kubectl get svc` : les Services ClusterIP des bases et des microservices, et le NodePort `gateway-nodeport` (`9000:30900`).*

![Résultat de kubectl get pvc](captures-td2/04-pvc.png)

*`kubectl get pvc` : les 3 PVC de 1Gi sont `Bound` (StorageClass `standard`).*

![Dashboard Minikube avec l’application déployée](captures-td2/07-dashboard-application.png)

*Dashboard (namespace `default`) avec l’application déployée : 9 Deployments, 9 Pods et 9 ReplicaSets `Running`.*

**Eureka** (phase 7) : `kubectl port-forward svc/discovery-service 8761:8761`, puis http://localhost:8761
Résultat : 5 services enregistrés et `UP` (`/eureka/apps`) : CONFIG-SERVICE, CATALOGUE-SERVICE, COMMANDE-SERVICE, PAIEMENT-SERVICE, GATEWAY-SERVICE. Chacun est enregistré avec l’**IP de son Pod** (10.244.0.x, `prefer-ip-address=true`) ; Eureka ne s’enregistre pas lui-même (`register-with-eureka=false`).

![Tableau de bord Eureka : les 5 services enregistrés](captures-td2/05-eureka.png)

*Tableau de bord Eureka : les cinq services clients sont `UP`, identifiés par le nom de leur Pod.*

**Tests des routes via la Gateway** (phases 7 et 9) :
```
./scripts/k8s-test.sh            # port-forward vers gateway-service, puis scripts/test-api.sh
```
Résultat : toutes les routes répondent dès le premier passage (aucun 503 observé) :
- `POST /api/v1/produits` : produit créé (id 1) ; `GET /api/v1/produits` le renvoie ;
- `POST /api/v1/commandes` : commande 1 `EN_ATTENTE`, `montantTotal` 159.8, avec `produitNom` et `prixUnitaire` obtenus auprès du catalogue (**OpenFeign commande → catalogue**) ;
- `POST /api/v1/paiements` : paiement 1 `ACCEPTE`, montant 159.8 lu dans la commande (**OpenFeign paiement → commande**) ;
- produit invalide : **400** `Validation Error` ; `GET /api/v1/produits/9999` : **404** `Not Found`.

![Tests de l’API à travers la Gateway (port-forward)](captures-td2/06-routes-gateway.png)

*`./scripts/k8s-test.sh` (second passage) : produit, commande et paiement n°2 créés à travers la Gateway, puis erreurs 400 et 404.*

**Persistance** (phase 8) : créer un produit, supprimer le Pod de la base, attendre sa recréation, puis vérifier que le produit existe toujours.
```
kubectl delete pod -l app=catalogue-db
kubectl get pods -l app=catalogue-db -w
```
Résultat : le Pod `catalogue-db-976c7c989-ztlhs` supprimé à 22:55:48 est remplacé par `catalogue-db-976c7c989-65k76`, `Ready` 7 s plus tard. `GET /api/v1/produits` renvoie toujours le produit 1 (HTTP 200 dès la première requête) : les données sont sur le PVC et non dans le Pod.

### Phase 10 – NodePort et Ingress
```
minikube service gateway-nodeport --url
kubectl get ingress
minikube tunnel                  # sous Windows/WSL avec le driver Docker, rend l’Ingress joignable sur 127.0.0.1
curl -H "Host: ecommerce.local" http://127.0.0.1/api/v1/produits
```
Résultat :
- **NodePort** : l’accès direct à l’IP du nœud (`curl http://192.168.49.2:30900/...`) échoue depuis WSL (expiration), car le réseau Docker de Minikube se trouve dans la VM de Docker Desktop. `minikube service gateway-nodeport --url` ouvre un tunnel et affiche `http://127.0.0.1:39805` (port local aléatoire ; « the terminal needs to be open to run it ») : les 3 routes `/api/v1/produits`, `/api/v1/commandes` et `/api/v1/paiements` répondent 200.
- **Ingress** : `ecommerce-ingress` (classe nginx, adresse 192.168.49.2). Test depuis le nœud (`minikube ssh`, `curl -H "Host: ecommerce.local" http://localhost/api/v1/...`) : les 3 routes répondent 200 ; sans l’en-tête `Host`, le contrôleur renvoie 404 (aucune règle ne correspond).
- **Solution retenue sous WSL** : `minikube tunnel` lancé dans un terminal séparé (mot de passe `sudo` demandé), puis `curl -H "Host: ecommerce.local" http://127.0.0.1/api/v1/...` depuis WSL : `produits`, `commandes` et `paiements` répondent 200 avec les données déjà créées ; sans l’en-tête `Host`, réponse 404.

![Routes testées à travers l’Ingress](captures-td2/08-routes-ingress.png)

*Les 3 routes à travers l’Ingress (`minikube tunnel`, `Host: ecommerce.local`) : HTTP 200.*

### Phase 11 – Observabilité, résilience et montée en charge
```
kubectl logs deployment/gateway-service
kubectl logs deployment/catalogue-service
kubectl describe pod <nom-du-pod>
kubectl delete pod -l app=catalogue-service          # recréation par le Deployment
kubectl scale deployment/catalogue-service --replicas=2
kubectl get pods -o wide
kubectl scale deployment/catalogue-service --replicas=0   # arrêt temporaire du catalogue
kubectl scale deployment/catalogue-service --replicas=1
```
Résultat :
- **Logs** : la Gateway démarre en 11,5 s (`Started GatewayApplication in 11.521 seconds`) et s’enregistre dans Eureka ; les logs du catalogue montrent les requêtes reçues (`GET /api/v1/produits`, `Resource not found ... 9999`). `kubectl logs deployment/catalogue-service -c wait-for-dependencies` affiche l’attente successive d’Eureka, du Config Server et de PostgreSQL, puis `Dependances pretes`.
- **`kubectl describe pod`** : init container `Completed` (code 0), image `catalogue-service:1.0` « already present on machine » (`imagePullPolicy: Never`), requêtes 100m CPU / 448Mi, limite 768Mi, QoS `Burstable`, les 3 probes avec leurs paramètres, et 4 échecs passagers de la startupProbe pendant le démarrage de la JVM.
- **Suppression du Pod catalogue** : le Deployment recrée immédiatement un Pod, `Ready` en **21 s**. Pendant la coupure, la Gateway répond 503 ; elle renvoie de nouveau 200 au bout de **72 s**, le temps qu’Eureka et le cache du load balancer de la Gateway remplacent l’ancienne adresse IP.
- **2 réplicas** : le second Pod est `Ready` en 21 s, sur une autre IP (10.244.0.19 et 10.244.0.20) ; les deux apparaissent dans les endpoints du Service et dans Eureka (22 s). La Gateway commence à utiliser la nouvelle instance après environ 19 s de trafic, puis répartit la charge à parts égales : **20 requêtes sur 40 pour chaque Pod** (round-robin de Spring Cloud LoadBalancer).
- **Catalogue arrêté (`--replicas=0`)** : `GET /api/v1/commandes` et `GET /api/v1/paiements` répondent toujours 200 ; `POST /api/v1/commandes` renvoie **503** `Service Communication Error` (l’appel OpenFeign vers le catalogue échoue, commande-service reste disponible). `GET /api/v1/produits` reste sans réponse pendant environ 35 s (la Gateway tente encore les adresses des Pods supprimés), puis renvoie le **503** `Service Unavailable` de la Gateway.
- **Retour à 1 réplica** : Pod `Ready` en 16 s ; `GET /api/v1/produits` à nouveau 200 après 17 s ; la création de commande ne réussit qu’après **60 s** (HTTP 201, commande 3), car commande-service a son propre cache Eureka pour OpenFeign. Les tentatives en 503 n’ont créé aucune commande.

### Phase 12 – Nettoyage
```
./scripts/k8s-clean.sh           # supprime tout sauf les PVC, puis minikube stop
```
Résultat : en 23 s, suppression de la ConfigMap, du Secret, des 9 Deployments, des 10 Services (dont `gateway-nodeport`) et de l’Ingress ; les 3 PVC (`catalogue-db-pvc`, `commande-db-pvc`, `paiement-db-pvc`) restent `Bound` avec leurs données ; `minikube stop` : « 1 node stopped ».

## Difficultés rencontrées et solutions

| Difficulté | Solution |
|---|---|
| Mémoire de WSL limitée à 7,6 Go par défaut | Fichier `C:\Users\sofia\.wslconfig` avec `memory=12GB`, puis `wsl --shutdown` |
| Mémoire par défaut de Minikube insuffisante pour 6 JVM et 3 bases | `minikube start --memory=7g --cpus=4` et limites de mémoire sur chaque Pod |
| Minikube ne voit pas les images du Docker de l’hôte | `minikube image load` et `imagePullPolicy: Never` |
| Aucun ordre de démarrage garanti par Kubernetes | Init containers qui attendent Eureka, le Config Server et la base, plus les probes |
| Le Config Server perd son profil `native` si l’on définit `SPRING_PROFILES_ACTIVE` | `SPRING_PROFILES_ACTIVE=native,kubernetes` pour ce seul service |
| Premier `minikube start` en échec : `certificate apiserver-kubelet-client not signed by CA certificate ca` (volume Docker `minikube` d’un ancien cluster, avec d’anciens certificats) | `minikube delete` (supprime le conteneur et le volume), puis `./scripts/k8s-start.sh` sur un cluster neuf |
| IP de Minikube (192.168.49.2) injoignable depuis WSL : `curl http://192.168.49.2:30900` expire | NodePort : `minikube service gateway-nodeport --url` (tunnel vers `127.0.0.1:<port>`) ; Ingress : `minikube tunnel` dans un terminal séparé, puis `curl -H "Host: ecommerce.local" http://127.0.0.1/...` |
| Après la recréation ou l’arrêt d’un Pod, 503 ou requêtes sans réponse pendant 35 à 72 s alors que le Pod est déjà `Ready` | Comportement normal d’Eureka et des caches du load balancer (Gateway, OpenFeign) : attendre la mise à jour du registre, comme au TD1 |

## Captures (livrables)

Les captures sont intégrées dans les sections ci-dessus. Elles sont aussi disponibles dans le dossier [`docs/captures-td2`](captures-td2) :

| Fichier | Contenu |
|---|---|
| `01-dashboard-initial.png` | Dashboard Minikube avant le déploiement |
| `02-pods-ready.png` | Les 9 Pods `Running` et `Ready` (`kubectl get pods`) |
| `03-services.png` | Les Services (`kubectl get svc`) |
| `04-pvc.png` | Les 3 PVC `Bound` (`kubectl get pvc`) |
| `05-eureka.png` | Tableau de bord Eureka avec les services enregistrés |
| `06-routes-gateway.png` | Tests des routes à travers la Gateway (port-forward) |
| `07-dashboard-application.png` | Dashboard Minikube avec l’application déployée |
| `08-routes-ingress.png` | Tests des routes à travers l’Ingress |

## Journal d’exécution

| Date | Action | Résultat |
|---|---|---|
| 2026-12-14 | Préparation des manifests, des scripts et de la documentation (sans exécution) | À exécuter sur le PC |
| 2026-12-14 | Phase 2 : vérification des outils, `./scripts/build-images.sh` | `BUILD SUCCESS`, 6 images `:1.0` construites en 1 min 19 s |
| 2026-12-14 | Phase 3 : `./scripts/k8s-start.sh` | Échec (certificats d’un ancien cluster resté dans le volume Docker `minikube`) ; `minikube delete` puis relance : cluster `Ready` en 1 min 14 s, addons dashboard, metrics-server et ingress activés |
| 2026-12-14 | Phase 5 : `./scripts/k8s-load-images.sh` | 6 images chargées dans Minikube en 3 min 32 s |
| 2026-12-14 | Phase 4 : `minikube dashboard` | Dashboard ouvert, capture `01-dashboard-initial.png` |
| 2026-12-14 | Correction : `k8s/20-` à `30-*-deployment.yaml` (init containers) | Coquille « Attente de le Config Server » → « Attente du Config Server » (message de log uniquement) |
| 2026-12-14 | Phases 6 à 9 : `./scripts/k8s-deploy.sh` | 9 Pods `Running`/`Ready` en 54 s, 0 redémarrage, 3 PVC `Bound`, probes en 200 |
| 2026-12-14 | Phase 7 : Eureka (port-forward 8761) | 5 services `UP`, enregistrés avec l’IP de leur Pod |
| 2026-12-14 | Phases 7 et 9 : `./scripts/k8s-test.sh` | Produit, commande et paiement créés (OpenFeign OK), 400 et 404 conformes |
| 2026-12-14 | Phase 8 : suppression du Pod `catalogue-db` | Pod recréé en 7 s, produit toujours présent |
| 2026-12-14 | Phase 10 : NodePort | IP du nœud injoignable depuis WSL ; `minikube service gateway-nodeport --url` → `http://127.0.0.1:39805`, 3 routes en 200 |
| 2026-12-14 | Phase 10 : Ingress testé depuis le nœud (`minikube ssh`) | 3 routes en 200 avec `Host: ecommerce.local`, 404 sans |
| 2026-12-14 | Phase 10 : Ingress depuis WSL avec `minikube tunnel` | 3 routes en 200 sur `http://127.0.0.1` avec `Host: ecommerce.local`, 404 sans |
| 2026-12-14 | Phase 11 : logs et `describe` | Init container `Completed`, probes et ressources conformes aux manifests |
| 2026-12-14 | Phase 11 : suppression du Pod catalogue | Pod recréé et `Ready` en 21 s, Gateway de nouveau en 200 après 72 s |
| 2026-12-14 | Phase 11 : 2 réplicas du catalogue | 2 Pods `Ready` en 21 s, répartition 20/20 sur 40 requêtes |
| 2026-12-14 | Phase 11 : catalogue à 0 puis 1 réplica | Commandes et paiements toujours lisibles, création de commande en 503 ; rétablissement complet en 60 s |
| 2026-12-14 | Phase 12 : `./scripts/k8s-clean.sh` | Ressources du TD supprimées, 3 PVC conservés, Minikube arrêté |
| 2026-12-15 | Insertion des 8 captures dans le compte rendu | Captures placées dans les phases 4, 6 à 9 et 10, tableau des captures |
