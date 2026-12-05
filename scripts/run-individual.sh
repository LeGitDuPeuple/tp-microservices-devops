#!/usr/bin/env bash
# TD partie 14 : execution INDIVIDUELLE des conteneurs (sans Docker Compose).
# Prerequis : images construites (scripts/build-images.sh) et "docker compose down" fait
# (les noms de conteneurs sont les memes que dans docker-compose.yml).
set -euo pipefail

NET=univ-net-manual
EUREKA=http://discovery-service:8761/eureka/
CONFIG=http://config-service:8888

wait_healthy() {  # attend que /actuator/health reponde UP
  local name=$1 port=$2
  echo -n "   attente de $name"
  for i in $(seq 1 60); do
    if curl -fs "http://localhost:$port/actuator/health" >/dev/null 2>&1; then echo " -> UP"; return 0; fi
    echo -n "."; sleep 3
  done
  echo " -> TIMEOUT (voir: docker logs $name)"; return 1
}

echo "==> 1. Creation du reseau Docker $NET"
docker network create "$NET" 2>/dev/null || echo "   (reseau deja existant)"

echo "==> 2a. Infrastructure : Eureka puis Config Server"
docker run -d --name discovery-service --network "$NET" -p 8761:8761 \
  -e EUREKA_HOSTNAME=discovery-service discovery-service:1.0
wait_healthy discovery-service 8761

docker run -d --name config-service --network "$NET" -p 8888:8888 \
  -e EUREKA_URL=$EUREKA config-service:1.0
wait_healthy config-service 8888

echo "==> 2b. Bases PostgreSQL (une par service metier)"
for s in catalogue:5433 commande:5434 paiement:5435; do
  name=${s%%:*}; port=${s##*:}
  docker run -d --name ${name}-db --network "$NET" -p ${port}:5432 \
    -e POSTGRES_DB=${name}_db -e POSTGRES_USER=$name -e POSTGRES_PASSWORD=$name \
    -v ${name}-data-manual:/var/lib/postgresql/data postgres:16-alpine
done
sleep 5

echo "==> 2c. Services metier"
for s in catalogue:8081 commande:8082 paiement:8083; do
  name=${s%%:*}; port=${s##*:}
  docker run -d --name ${name}-service --network "$NET" -p ${port}:${port} \
    -e CONFIG_SERVER_URL=$CONFIG -e EUREKA_URL=$EUREKA \
    -e DB_URL=jdbc:postgresql://${name}-db:5432/${name}_db \
    -e DB_USER=$name -e DB_PASSWORD=$name \
    ${name}-service:1.0
done
for s in catalogue:8081 commande:8082 paiement:8083; do wait_healthy ${s%%:*}-service ${s##*:}; done

echo "==> 2d. Gateway"
docker run -d --name gateway-service --network "$NET" -p 9000:9000 \
  -e CONFIG_SERVER_URL=$CONFIG -e EUREKA_URL=$EUREKA gateway-service:1.0
wait_healthy gateway-service 9000

echo "==> 4. Conteneurs en cours d'execution"
docker ps --format "table {{.Names}}\t{{.Status}}\t{{.Ports}}"
echo "Logs d'un conteneur : docker logs -f catalogue-service"
echo "Tableau de bord Eureka : http://localhost:8761"
