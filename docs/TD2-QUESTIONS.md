# TD2 – Réponses aux questions

**Sofiane SAHRAOUI**

## Phase 1 – Quelles différences observez-vous entre l’orchestration avec Docker Compose (TD n°1) et Kubernetes (TD n°2) ?

Docker Compose et Kubernetes permettent tous les deux de lancer plusieurs conteneurs, mais ils n’ont pas le même objectif : Docker Compose sert surtout à lancer une application sur un poste de développement, alors que Kubernetes sert à la faire tourner et à la maintenir en production.

- **La description** : avec Docker Compose, toute l’application est décrite dans un seul fichier `docker-compose.yml`. Avec Kubernetes, chaque élément est une ressource séparée (Deployment, Service, ConfigMap, Secret, PVC, Ingress).
- **L’ordre de démarrage** : Docker Compose gère un ordre avec `depends_on`. Kubernetes, lui, lance tout en même temps : il faut donc vérifier soi-même que les dépendances sont prêtes, par exemple avec des init containers et des probes.
- **L’auto-réparation** : Kubernetes surveille en permanence l’état souhaité. Par exemple, si un Pod est supprimé, le Deployment en recrée un automatiquement.
- **La montée en charge** : avec Kubernetes, une seule commande (`kubectl scale`) suffit pour lancer plusieurs instances d’un service, et le Service répartit les requêtes entre elles.
- **La configuration** : Docker Compose utilise des variables d’environnement et un fichier `.env`. Kubernetes propose des objets dédiés : les ConfigMaps pour la configuration et les Secrets pour les mots de passe.

Pour conclure, Docker Compose est plus simple à prendre en main, mais Kubernetes apporte la résilience et la scalabilité nécessaires en production.

## Phase 2 – Quels risques et quelles contraintes présente l’utilisation de Docker avec l’option `--privileged` ?

L’option `--privileged` donne au conteneur presque tous les droits de la machine hôte. Elle est nécessaire pour faire tourner Minikube à l’intérieur d’un conteneur, mais elle supprime une grande partie de l’isolation.

- **La sécurité** : un conteneur privilégié a accès aux périphériques et au noyau de l’hôte. De ce fait, si le conteneur est compromis, un attaquant peut prendre le contrôle de toute la machine.
- **L’isolation** : le conteneur n’est plus vraiment isolé. Une erreur à l’intérieur (par exemple une mauvaise commande sur les disques ou le réseau) peut impacter directement l’hôte.
- **La portabilité** : ce mode dépend du système hôte, du moteur Docker et des droits disponibles. Il ne fonctionne pas sur toutes les machines, ni dans beaucoup d’environnements d’entreprise ou de cloud qui l’interdisent.

**Choix retenu** : Minikube avec le driver Docker directement sur l’hôte (mode recommandé par l’énoncé). Il ne demande pas de conteneur privilégié géré à la main, il fonctionne sous Windows avec WSL 2 et Docker Desktop, et il est plus simple à démarrer et à diagnostiquer.

## Phase 3 – Rôle du control plane et intérêt de Minikube pour les travaux pratiques

Le control plane est le « cerveau » du cluster Kubernetes : il prend les décisions et vérifie en permanence que l’état réel correspond à l’état demandé.

- **L’API Server** : c’est le point d’entrée du cluster. Toutes les commandes `kubectl` passent par lui.
- **etcd** : c’est la base de données du cluster, qui stocke l’état de toutes les ressources.
- **Le scheduler** : il choisit sur quel nœud placer chaque nouveau Pod.
- **Le controller manager** : il fait tourner les contrôleurs, par exemple celui des Deployments, qui recrée les Pods manquants.

Minikube est adapté aux travaux pratiques, car il crée un cluster Kubernetes complet sur une seule machine, en une seule commande. De ce fait, il permet de manipuler les vraies ressources Kubernetes (Deployments, Services, Ingress, PVC…) sans payer ni configurer un cluster dans le cloud.

## Phase 4 – Quelles informations peut-on obtenir avec le Dashboard qui facilitent le diagnostic des déploiements ?

Le Dashboard Kubernetes est une interface web qui affiche l’état du cluster, ce qui évite de taper de nombreuses commandes `kubectl`.

- **L’état des Pods** : on voit tout de suite si un Pod est en cours d’exécution, en attente, en échec ou s’il redémarre en boucle, avec son nombre de redémarrages.
- **Les événements** : par exemple, une image introuvable (`ErrImageNeverPull`), une probe qui échoue ou un manque de mémoire.
- **Les logs** : il est possible de consulter les logs de chaque conteneur directement depuis l’interface.
- **Les Deployments et les Services** : on vérifie le nombre de réplicas prêts par rapport au nombre demandé, et les Pods associés à chaque Service.
- **Les ressources** : avec l’addon metrics-server, on voit notamment la consommation de CPU et de mémoire de chaque Pod.

## Phase 5 – Pourquoi Kubernetes ne peut-il pas toujours utiliser directement une image présente uniquement dans le Docker Engine de l’hôte ?

Avec le driver Docker, Minikube tourne lui-même dans un conteneur, avec son **propre moteur de conteneurs** et donc son propre stock d’images. Il ne voit pas les images construites dans le Docker de l’hôte.

- **Les images doivent être copiées** : c’est le rôle de la commande `minikube image load`, qui copie l’image de l’hôte vers Minikube.
- **Ou passer par un registre** : par exemple Docker Hub. Kubernetes télécharge alors l’image comme il le ferait en production.
- **`imagePullPolicy`** : nos manifests utilisent `Never`, pour que Kubernetes utilise l’image chargée localement au lieu d’essayer de la télécharger depuis Internet, où elle n’existe pas.

De plus, dans un vrai cluster à plusieurs nœuds, chaque nœud doit pouvoir récupérer l’image : c’est pourquoi on utilise en général un registre en production.

## Phase 6 – Quelle différence existe-t-il entre Deployment, Pod, Service et Ingress ? Pourquoi les labels doivent-ils correspondre aux selectors ?

- **Pod** : c’est la plus petite unité de Kubernetes. Il contient un ou plusieurs conteneurs, par exemple le conteneur de `catalogue-service`. Un Pod est éphémère, et son adresse IP change à chaque recréation.
- **Deployment** : il décrit l’état souhaité (image, nombre de réplicas, probes…) et crée les Pods correspondants. Si un Pod disparaît, le Deployment en recrée un automatiquement.
- **Service** : il fournit une adresse et un nom DNS stables (par exemple `catalogue-service`) vers un groupe de Pods, et répartit les requêtes entre eux. Il permet notamment la communication interne au cluster.
- **Ingress** : il expose des routes HTTP vers l’extérieur du cluster. Dans notre cas, il redirige `/api/v1/...` vers le Service de la Gateway.

**Labels et selectors** : Kubernetes ne relie pas les ressources par leur nom, mais par leurs labels. Le Deployment utilise son selector pour retrouver les Pods qu’il gère, et le Service utilise le sien pour savoir vers quels Pods envoyer le trafic. De ce fait, si les labels des Pods ne correspondent pas au selector, le Deployment ne retrouve pas ses Pods (il refuse même d’être créé), et le Service n’a aucun Pod vers lequel envoyer les requêtes.

## Phase 7 – Quel est le rôle respectif du Service Kubernetes, d’Eureka et de Spring Cloud Gateway ?

Ces trois composants participent à la communication, mais à des niveaux différents :

- **Le Service Kubernetes** : il agit au niveau du réseau du cluster. Il donne un nom DNS stable à un groupe de Pods (par exemple `config-service:8888`) et répartit les connexions entre eux.
- **Eureka** : il agit au niveau de l’application. Chaque microservice s’y enregistre sous son nom logique, et la Gateway et OpenFeign l’interrogent pour connaître les instances disponibles (`lb://catalogue-service`).
- **Spring Cloud Gateway** : c’est le point d’entrée unique des API. Il route les requêtes `/api/v1/produits`, `/api/v1/commandes` et `/api/v1/paiements` vers le bon microservice.

Dans Kubernetes, les Services et Eureka font en partie le même travail (la découverte de services). Nous gardons Eureka pour réutiliser le code du TD1 sans le modifier. En production, on pourrait s’en passer et utiliser directement les Services Kubernetes.

## Phase 8 – À quoi servent PVC, Secret et ConfigMap ? Pourquoi ne faut-il pas utiliser localhost dans les URL JDBC d’un Pod applicatif ?

- **PersistentVolumeClaim (PVC)** : c’est une demande d’espace de stockage persistant. Par exemple, chaque base PostgreSQL utilise son propre PVC, ce qui permet de conserver les données même si le Pod de la base est supprimé ou recréé.
- **Secret** : il stocke les données sensibles, comme les mots de passe des bases, sans les écrire dans l’image ou dans les manifests des Deployments. Attention : par défaut, les données d’un Secret sont seulement encodées en base64, et non chiffrées.
- **ConfigMap** : il stocke la configuration non sensible, comme les URL d’Eureka, du Config Server et des bases. Cela permet notamment de changer la configuration sans reconstruire les images.

**Pourquoi pas localhost** : dans un Pod, `localhost` désigne le Pod lui-même. Si `catalogue-service` utilisait `jdbc:postgresql://localhost:5432/...`, il chercherait la base à l’intérieur de son propre Pod, où elle n’existe pas. La base tourne dans un autre Pod : il faut donc utiliser le nom DNS de son Service (`catalogue-db`), que Kubernetes traduit vers le bon Pod, même si celui-ci change d’adresse IP.

## Phase 10 – Quel est l’intérêt d’un Ingress par rapport à plusieurs NodePorts ? Quelle est la différence entre Ingress et API Gateway ?

**Ingress par rapport aux NodePorts :**
- **Un seul point d’entrée** : avec des NodePorts, chaque service exposé utilise un port différent (entre 30000 et 32767), difficile à retenir et à sécuriser. L’Ingress centralise tout sur les ports HTTP standards (80 et 443).
- **Le routage HTTP** : l’Ingress peut diriger les requêtes selon le nom de domaine et le chemin (par exemple `/api/v1/produits`), ce qu’un NodePort ne sait pas faire.
- **Des fonctionnalités en plus** : par exemple la gestion du HTTPS (certificats TLS) à un seul endroit.

**Ingress et API Gateway :**
- **L’Ingress** fait partie de l’infrastructure Kubernetes. Il fait entrer le trafic HTTP dans le cluster et le dirige vers des Services, sans rien connaître de l’application.
- **L’API Gateway** (Spring Cloud Gateway) fait partie de l’application. Elle connaît les microservices grâce à Eureka et pourrait notamment ajouter de la logique applicative : authentification, limitation du nombre de requêtes, transformation des requêtes, etc.

Dans notre architecture, les deux sont complémentaires : l’Ingress fait entrer les requêtes dans le cluster, puis la Gateway les route vers le bon microservice.

## Phase 11 – Quelles limites de haute disponibilité subsistent dans un cluster Minikube à un seul nœud ?

Kubernetes sait recréer un Pod ou répartir la charge entre plusieurs réplicas, mais avec un seul nœud, plusieurs limites subsistent :

- **Un seul point de panne** : si le nœud Minikube (ou la machine qui l’héberge) tombe, toute l’application s’arrête. Kubernetes ne peut pas déplacer les Pods sur un autre nœud.
- **Un control plane unique** : l’API Server et etcd ne sont pas répliqués. S’ils tombent, plus aucune action n’est possible sur le cluster.
- **Des ressources partagées** : tous les réplicas tournent sur la même machine. Augmenter le nombre de réplicas protège donc contre le plantage d’un Pod, mais pas contre un manque de mémoire ou de CPU de la machine.
- **Le stockage local** : les volumes persistants sont stockés sur le disque du nœud. Si ce disque est perdu, les données des bases le sont aussi.
- **Des services non répliqués** : Eureka, le Config Server et les bases PostgreSQL n’ont qu’une seule instance. De ce fait, leur redémarrage provoque une courte interruption.

## Phase 12 – Différence entre supprimer un Deployment, supprimer un PVC et arrêter le cluster

- **Supprimer un Deployment** : Kubernetes supprime le Deployment et tous ses Pods. L’application correspondante s’arrête, mais les données stockées dans les PVC sont conservées. Il suffit de réappliquer le manifest pour relancer l’application.
- **Supprimer un PVC** : le volume associé est libéré et, avec la StorageClass par défaut de Minikube, **les données sont définitivement supprimées**. C’est l’opération la plus risquée.
- **Arrêter le cluster** (`minikube stop`) : tout le cluster est mis en pause, mais les ressources (Deployments, Services, PVC) et les données sont conservées. Au prochain `minikube start`, Kubernetes recrée automatiquement les Pods dans l’état demandé.

Pour conclure, dans notre script de nettoyage, nous supprimons les ressources du TD sans supprimer les PVC, afin de conserver les données pour une prochaine séance.
