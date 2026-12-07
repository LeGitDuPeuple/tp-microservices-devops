# TP1 Microservices – Partie théorique

**Sofiane SAHRAOUI**

## Partie 1 - Questions de compréhension

### 1. Définir l’architecture microservices.

Une approche microservices est une conception logicielle visant à découper une application en plusieurs microservices autonomes et faiblement couplés. Chaque service est concentré sur une fonctionnalité de l’application (gestion des utilisateurs, paiement, etc.). De plus, cela permet notamment d’avoir une liberté sur les technologies choisies selon le service. Pour conclure, ce concept permet de développer et de déployer plus facilement.

### 2. Citer trois avantages des microservices.

1. Permet de développer et de déployer plus facilement qu’une architecture monolithique.
2. Chaque microservice peut avoir sa propre technologie, choisie selon le besoin.
3. L’autonomie des équipes : une équipe peut développer, tester et déployer un ou plusieurs microservices de bout en bout.

### 3. Quelle différence existe-t-il entre microservices et architecture monolithique ?

La principale différence entre ces deux architectures est la structure de l’application. Une architecture monolithique a toutes ses fonctionnalités regroupées dans un seul bloc de code. La conséquence directe de cela est que l’ensemble des fonctionnalités doivent être développées, testées et déployées ensemble. À l’inverse, comme dit précédemment, l’architecture microservices découpe l’application en plusieurs services autonomes. Si une panne survient dans une architecture microservices, il est possible de ne redéployer que le service concerné, et de manière générale, la panne se limitera à un seul service. En revanche, avec une architecture monolithique, une panne impactera l’ensemble de l’application.

### 4. Pourquoi la conteneurisation est-elle importante pour les microservices ?

La conteneurisation est importante pour les microservices, car elle offre une indépendance, une flexibilité et une standardisation adaptées à ce type d’architecture.

Elle apporte notamment :

- **L’isolation** : chaque microservice tourne dans son propre conteneur Docker, qui embarque tout ce dont le microservice a besoin (bibliothèques, dépendances, etc.). Par exemple, cela permet de déployer un microservice en particulier, ou encore d’utiliser le même langage pour deux microservices, mais dans des versions différentes.
- **La portabilité** : comme mentionné dans le point précédent, un conteneur Docker embarque tout ce dont l’application a besoin pour fonctionner. Le conteneur peut donc tourner aussi bien sur le poste du développeur que sur un serveur de test ou de production.
- **Un déploiement rapide** : chaque service est emballé dans sa propre image, qui peut être créée, versionnée et déployée séparément. Cela permet une mise en production de bout en bout d’un service autonome.
- **La scalabilité** : un conteneur démarre en quelques secondes et consomme moins de ressources qu’une machine virtuelle (VM). En cas de fort trafic sur une période donnée, il est possible de lancer plusieurs instances d’un service et de répartir les requêtes entre elles (par exemple pour le système de paiement pendant les soldes).
- **L’orchestration** : avec des dizaines de services, il devient impossible de tout gérer à la main. Kubernetes est un outil qui permet d’orchestrer les conteneurs Docker d’une application. Il peut notamment gérer automatiquement la scalabilité de l’application (comme cité dans le point précédent), ou encore redémarrer automatiquement un conteneur qui a planté.

### 5. Quels sont les avantages des conteneurs par rapport aux machines virtuelles ?

Les conteneurs présentent plusieurs avantages par rapport aux machines virtuelles :

- **Légèreté et taille réduite** : un conteneur Docker est plus léger qu’une machine virtuelle. De manière générale, un conteneur Docker pèse quelques dizaines de Mo, alors qu’une machine virtuelle pèse plusieurs Go. Cela s’explique notamment par le fait que la machine virtuelle embarque un système d’exploitation complet.
- **Démarrage quasi instantané** : grâce à sa légèreté, un conteneur Docker démarre en quelques secondes, alors qu’une machine virtuelle peut mettre plusieurs minutes à démarrer.
- **Portabilité** : une image Docker tourne de la même façon sur n’importe quelle machine qui a un moteur de conteneurs.
- **Gestion des ressources** : un conteneur Docker consomme beaucoup moins de RAM et de CPU qu’une machine virtuelle. Il est donc beaucoup plus facile de multiplier les conteneurs sur un seul serveur.
- **Adaptation aux architectures microservices** : pour toutes les raisons évoquées précédemment, le conteneur Docker répond parfaitement aux besoins d’une architecture microservices.

## Partie 2 - Docker

### 1. Expliquer le rôle de Docker dans une architecture microservices.

Dans une architecture microservices, Docker permet d’encapsuler chaque microservice de l’application dans un conteneur. Ce conteneur regroupe tout ce qui est nécessaire pour faire tourner le service de manière isolée. De ce fait, il est possible de développer, de tester et de déployer un service de bout en bout, indépendamment des autres services de l’application.

### 2. Que contient un conteneur ?

Un conteneur Docker contient:

1. **L’application elle-même** : Le conteneur Docker contient le code compilé de l’application (par exemple un fichier JAR pour une application Spring Boot).
2. **L’environnement d’exécution** : par exemple Node.js, Python, Java (la JVM), selon le langage du service en question.
3. **Les dépendances et bibliothèques** : Le conteneur contient l’ensemble des dépendances et bibliothèque dont l’application a besoin pour tourner (paquets npm, librairies etc.).
4. **Les fichiers système de base** : Il contient une version minimale d’une distribution Linux (Alpine, Debian…), avec les outils indispensables. Ce n’est pas un système d’exploitation complet, puisqu’il n’y a pas de noyau : le conteneur utilise celui de la machine hôte.
5. **La configuration** : variables d’environnement, ports exposés, commande de démarrage.

### 3. Quelle est la différence entre une image Docker et un conteneur Docker ?

Une image Docker est un modèle en lecture seule qui contient tout ce qui est nécessaire pour faire tourner une application : son code, ses dépendances et sa configuration. Elle est construite à partir d’un Dockerfile et peut être stockée sur un registre comme Docker Hub. Un conteneur Docker, lui, est une instance en cours d’exécution de cette image. Docker y ajoute une couche modifiable, ce qui permet au conteneur de fonctionner sans altérer l’image d’origine. On peut ainsi lancer plusieurs conteneurs à partir d’une même image.

### 4. Donner les avantages de Docker en matière de portabilité, de reproductibilité et de déploiement.

Docker apporte plusieurs avantages en matière de portabilité, de reproductibilité et de déploiement :

- **Portabilité** : comme mentionné précédemment, un conteneur Docker embarque tout ce dont l’application a besoin pour fonctionner. De ce fait, une même image peut tourner de la même manière sur le poste du développeur, sur un serveur de test ou en production.
- **Reproductibilité** : l’environnement d’un conteneur est décrit dans un Dockerfile, qui peut être versionné dans Git. Par exemple, un nouveau développeur peut récupérer le même environnement que le reste de l’équipe, sans devoir tout installer à la main.
- **Déploiement** : une fois l’image créée, il suffit de la récupérer depuis un registre comme Docker Hub et de lancer le conteneur. Le déploiement est donc rapide et peut notamment être automatisé. En cas de problème, il est aussi possible de revenir à la version précédente de l’image.

Pour conclure, Docker permet à l’application de fonctionner de la même manière dans tous les environnements.

## Partie 3 - Docker Compose

### 1. Pourquoi utiliser Docker Compose ?

Docker Compose est un outil qui permet de définir et de lancer une application composée de plusieurs conteneurs Docker. Il est particulièrement adapté aux architectures microservices, où chaque service tourne dans son propre conteneur.

- **Un seul fichier de configuration** : l’ensemble des services de l’application est décrit dans un fichier **docker-compose.yml** (images utilisées, ports, variables d’environnement, volumes, etc.). De ce fait, il n’est plus nécessaire de lancer chaque conteneur à la main avec une longue commande **docker run**.
- **Une seule commande** : la commande **docker compose up** permet de démarrer tous les conteneurs de l’application en même temps, et **docker compose down** permet de tout arrêter.
- **Gestion du réseau** : Docker Compose crée automatiquement un réseau commun entre les conteneurs. Chaque service peut donc communiquer avec un autre en utilisant simplement son nom. Par exemple, le service de paiement peut joindre la base de données à l’adresse **db** au lieu d’une adresse IP.
- **Ordre de démarrage** : il est possible d’indiquer qu’un service dépend d’un autre (avec **depends_on**). Par exemple, l’API ne démarre qu’après la base de données.
- **Reproductibilité** : comme le Dockerfile, le fichier **docker-compose.yml** peut être versionné dans Git. Toute l’équipe peut donc lancer exactement le même environnement en une seule commande.

### 2. Donner un exemple d’application nécessitant plusieurs conteneurs.

Une application de e-commerce est un bon exemple. Elle peut notamment être découpée en plusieurs conteneurs :

- **Le frontend** : l’interface utilisateur du site (par exemple en React, servie par Nginx).
- **Le service utilisateurs** : gestion des comptes, de l’inscription et de la connexion.
- **Le service catalogue** : gestion des produits et des stocks.
- **Le service de paiement** : traitement des commandes et des paiements.
- **La base de données** : par exemple PostgreSQL, pour stocker les données de l’application.
- **Le cache** : par exemple Redis, pour accélérer l’affichage des produits les plus consultés.

Chacun de ces éléments tourne dans son propre conteneur. Comme mentionné dans la question précédente, Docker Compose permet de tous les lancer en une seule commande et de les faire communiquer entre eux.

### 3. Que permet de simuler Docker Compose ?

Docker Compose permet de simuler, sur une seule machine, un environnement proche de celui de la production, avec l’ensemble des services de l’application qui tournent et communiquent entre eux.

- **Une architecture microservices complète** : le développeur peut lancer tous les services de l’application sur son poste, comme s’ils étaient déployés sur plusieurs serveurs.
- **Les échanges entre services** : grâce au réseau créé par Docker Compose, il est possible de tester la communication entre les microservices (appels d’API, accès à la base de données, etc.).
- **Un environnement de test** : cela permet notamment d’effectuer des tests d’intégration , c’est-à-dire de vérifier que les services fonctionnent bien ensemble, et pas seulement chacun de leur côté.

Il s’agit toutefois d’une simulation, car tous les conteneurs tournent sur une seule machine. Pour la production, où l’application doit être répartie sur plusieurs serveurs, on utilise plutôt un orchestrateur comme Kubernetes.

## Partie 4 - Kubernetes

### 1. Pourquoi Docker seul ne suffit-il pas toujours en production ?

Docker permet de créer et de lancer des conteneurs, mais il les gère surtout sur une seule machine. En production, une application microservices peut compter des dizaines de conteneurs répartis sur plusieurs serveurs, et Docker seul ne permet pas de tout gérer facilement.

- **Plusieurs serveurs** : Docker seul ne sait pas répartir automatiquement les conteneurs sur plusieurs machines. Si le serveur tombe en panne, tous les conteneurs qu’il héberge s’arrêtent.
- **Gestion des pannes** : si un conteneur plante, il faut le détecter et le relancer, si possible sur une autre machine. Docker seul le fait seulement de manière limitée, sur la même machine.
- **Scalabilité** : comme mentionné dans la partie 1, en cas de fort trafic, il faut pouvoir lancer plusieurs instances d’un service. Avec Docker seul, cela doit être fait à la main.
- **Mises à jour** : mettre à jour un service sans couper l’application demande d’arrêter et de relancer les conteneurs un par un, ce qui est long et risqué à faire manuellement.

De ce fait, en production, on utilise un orchestrateur comme Kubernetes, qui automatise toutes ces tâches.

### 2. Définir : Pod, Deployment, Service, PersistentVolumeClaim (PVC), Secret et ConfigMap.

- **Pod** : c’est la plus petite unité que Kubernetes peut gérer. Un pod contient un ou plusieurs conteneurs qui partagent la même adresse IP et le même stockage. En général, un pod contient un seul conteneur, par exemple un microservice. Un pod est éphémère : il peut être supprimé et recréé à tout moment.
- **Deployment** : il permet de décrire l’état souhaité d’une application, par exemple l’image à utiliser et le nombre de pods à faire tourner. Kubernetes s’assure ensuite que cet état est toujours respecté : si un pod plante, le Deployment en recrée un automatiquement. Il gère aussi les mises à jour et les retours à une version précédente.
- **Service** : comme les pods sont éphémères, leur adresse IP change à chaque fois qu’ils sont recréés. Un Service fournit donc un point d’accès fixe (un nom et une adresse stables) vers un groupe de pods, et répartit les requêtes entre eux. Par exemple, le service de paiement peut joindre la base de données grâce au nom de son Service, sans connaître l’adresse des pods.
- **PersistentVolumeClaim (PVC)** : c’est une demande d’espace de stockage persistant faite par un pod. Elle permet de conserver des données même si le pod est supprimé ou redémarré. Par exemple, une base de données PostgreSQL utilise un PVC pour ne pas perdre ses données.
- **Secret** : il permet de stocker des données sensibles, comme des mots de passe, des clés d’API ou des tokens, sans les écrire directement dans l’image ou dans le code. Par défaut, les données d’un Secret sont seulement encodées (en base64) et non chiffrées : il faut donc protéger l’accès au cluster.
- **ConfigMap** : il permet de stocker la configuration non sensible de l’application (URL, variables d’environnement, fichiers de configuration, etc.). Cela permet notamment de modifier la configuration sans devoir reconstruire l’image Docker.

### 3. Expliquer : rolling update, auto-scaling et haute disponibilité.

- **Rolling update** : c’est une méthode de mise à jour progressive. Au lieu d’arrêter tous les pods d’un coup, Kubernetes remplace les anciens pods par les nouveaux, petit à petit. De ce fait, l’application reste disponible pendant toute la mise à jour. En cas de problème, il est possible de revenir à la version précédente.
- **Auto-scaling** : Kubernetes peut ajuster automatiquement le nombre de pods d’un service en fonction de la charge, par exemple selon l’utilisation du CPU ou de la RAM.Pour imager cela, comme mentionné dans la partie 1, pendant les soldes, Kubernetes peut lancer plus de pods pour le service de paiement, puis en supprimer quand le trafic redevient normal.
- **Haute disponibilité** : c’est la capacité de l’application à rester accessible même en cas de panne. Pour cela, Kubernetes fait tourner plusieurs pods d’un même service sur différents serveurs. Si un pod ou un serveur tombe en panne, Kubernetes recrée automatiquement les pods sur une autre machine, et le Service redirige les requêtes vers les pods qui fonctionnent encore.

## Partie 5 - Questions avancées

### 1. Comparer Docker et Kubernetes.

Docker et Kubernetes ne sont pas concurrents mais complémentaires : Docker sert à créer et à lancer des conteneurs, tandis que Kubernetes sert à les orchestrer à grande échelle.

- **Rôle** : Docker permet de construire des images et de lancer des conteneurs. Kubernetes, lui, gère le déploiement et le fonctionnement de ces conteneurs en production.
- **Échelle** : Docker fonctionne principalement sur une seule machine. Kubernetes gère un cluster, c’est-à-dire un ensemble de plusieurs serveurs, et répartit les conteneurs entre eux.
- **Gestion des pannes** : avec Docker seul, un conteneur qui plante doit souvent être relancé à la main. Kubernetes détecte la panne et recrée automatiquement le pod, si besoin sur une autre machine.
- **Scalabilité** : avec Docker, il faut lancer les instances supplémentaires manuellement. Kubernetes peut notamment ajuster automatiquement le nombre de pods selon la charge (auto-scaling).
- **Complexité** : Docker est simple à prendre en main. Kubernetes est beaucoup plus complexe à installer et à maintenir, ce qui le rend surtout utile pour les applications de taille importante.

Pour conclure, dans une architecture microservices, on utilise souvent les deux : Docker pour construire les images de chaque service, et Kubernetes pour les déployer et les gérer en production.

### 2. Comparer monolithe modulaire et microservices.

Un monolithe modulaire est une application déployée en un seul bloc, mais dont le code est découpé en modules bien séparés (par exemple un module utilisateurs, un module paiement, etc.). Il se situe donc entre le monolithe classique et les microservices.

**Le monolithe modulaire :**

- **Déploiement** : toute l’application est déployée en une seule fois.
- **Communication** : les modules communiquent par de simples appels de fonctions, ce qui est rapide.
- **Technologies** : l’application utilise en général un seul langage et une seule technologie.
- **Données** : une seule base de données est souvent partagée par tous les modules.
- **Scalabilité** : en cas de fort trafic, il faut dupliquer toute l’application.
- **Complexité** : l’application est plus simple à développer, à tester et à superviser.

**Les microservices :**

- **Déploiement** : chaque service peut être déployé indépendamment des autres.
- **Communication** : les services communiquent par le réseau (API REST, messages, etc.), ce qui ajoute de la latence.
- **Technologies** : comme mentionné dans la partie 1, chaque service peut avoir sa propre technologie.
- **Données** : chaque service a en général sa propre base de données.
- **Scalabilité** : il est possible de multiplier uniquement le service concerné, par exemple le service de paiement pendant les soldes.
- **Complexité** : l’architecture demande une infrastructure plus lourde (Docker, Kubernetes, supervision, etc.).

De ce fait, le monolithe modulaire est souvent un bon point de départ pour un nouveau projet. Si l’application grandit, ses modules bien séparés peuvent ensuite être transformés en microservices.

### 3. Présenter les problèmes des microservices (latence, complexité, etc.).

Les microservices apportent de nombreux avantages, mais ils présentent aussi plusieurs inconvénients :

- **Latence** : les services communiquent entre eux par le réseau. Chaque appel prend du temps, et une seule requête utilisateur peut passer par plusieurs services, ce qui ralentit la réponse.
- **Complexité** : au lieu d’une seule application, il faut gérer des dizaines de services, chacun avec son code, son déploiement et sa configuration. Cela demande notamment des outils supplémentaires comme Docker, Kubernetes ou une chaîne CI/CD.
- **Cohérence des données** : chaque service ayant sa propre base de données, il devient difficile de garder des données cohérentes. Par exemple, lors d’une commande, le service de paiement et le service catalogue doivent tous les deux être mis à jour correctement.
- **Pannes en cascade** : si un service tombe en panne ou devient lent, les services qui dépendent de lui peuvent être bloqués à leur tour.
- **Débogage et supervision** : quand une erreur survient, il est plus difficile de trouver quel service est en cause. Cela nécessite de mettre en place une bonne observabilité (voir la question suivante).
- **Tests** : tester un service seul est simple, mais tester l’ensemble de l’application est plus compliqué, car il faut lancer tous les services ensemble.
- **Coût** : l’infrastructure nécessaire (serveurs, outils, supervision) et les compétences demandées aux équipes coûtent plus cher qu’avec une architecture monolithique.

Pour conclure, les microservices ne sont pas adaptés à tous les projets : pour une petite application, leurs inconvénients peuvent être plus importants que leurs avantages.

### 4. Expliquer l’observabilité : logs, métriques et tracing.

L’observabilité est la capacité à comprendre ce qui se passe à l’intérieur d’une application à partir des données qu’elle produit. Elle est particulièrement importante dans une architecture microservices, où une requête peut traverser plusieurs services. Elle repose sur trois éléments :

- **Logs** : ce sont des messages textuels enregistrés par l’application au fil de son fonctionnement (erreurs, connexions, actions des utilisateurs, etc.). Comme les services tournent dans de nombreux conteneurs, les logs sont en général centralisés dans un seul outil, par exemple la suite ELK (Elasticsearch, Logstash, Kibana), pour pouvoir les consulter facilement.
- **Métriques** : ce sont des valeurs chiffrées mesurées dans le temps, comme l’utilisation du CPU et de la RAM, le nombre de requêtes par seconde, le temps de réponse ou le taux d’erreurs. Elles permettent notamment de créer des tableaux de bord et des alertes, par exemple avec Prometheus et Grafana.
- **Tracing** : il permet de suivre le parcours complet d’une requête à travers les différents services. Chaque requête reçoit un identifiant unique, transmis d’un service à l’autre. Par exemple, si une commande met 5 secondes à s’afficher, le tracing permet de voir quel service est responsable de la lenteur. Des outils comme Jaeger ou OpenTelemetry sont souvent utilisés.

De ce fait, les trois éléments sont complémentaires : les métriques signalent qu’il y a un problème, le tracing indique dans quel service il se trouve, et les logs permettent de comprendre sa cause.

### 5. Expliquer le rôle de la CI/CD dans les microservices.

La CI/CD est un ensemble de pratiques qui permet d’automatiser les étapes entre l’écriture du code et sa mise en production.

- **CI (intégration continue)** : à chaque modification du code envoyée sur Git, le code est automatiquement compilé et testé. Cela permet de détecter rapidement les erreurs, avant qu’elles n’arrivent en production.
- **CD (déploiement continu)** : une fois les tests validés, l’application est automatiquement déployée, en test puis en production. Dans une architecture microservices, cela consiste notamment à construire l’image Docker du service, à l’envoyer sur un registre, puis à la déployer sur Kubernetes (par exemple avec un rolling update).
- **Un pipeline par service** : chaque microservice a en général son propre pipeline. De ce fait, une équipe peut mettre en production son service sans attendre les autres, ce qui rejoint l’autonomie des équipes citée dans la partie 1.
- **Fiabilité** : comme les étapes sont automatisées, les erreurs humaines sont limitées, et chaque déploiement suit toujours le même processus.
- **Rapidité** : avec des dizaines de services, il serait impossible de tout déployer à la main. La CI/CD permet d’effectuer plusieurs mises en production par jour.

Pour conclure, la CI/CD est indispensable dans une architecture microservices, car elle permet de profiter pleinement de leur principal avantage : pouvoir faire évoluer chaque service rapidement et indépendamment. Parmi les outils les plus utilisés, on peut citer GitLab CI, GitHub Actions ou Jenkins.
