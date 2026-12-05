#!/usr/bin/env bash
# TD parties 12 et 13 : compiler chaque microservice puis construire son image Docker.
set -euo pipefail
cd "$(dirname "$0")/.."

SERVICES="discovery-service config-service catalogue-service commande-service paiement-service gateway-service"

echo "==> Compilation de tous les services (mvn clean package)"
./mvnw -B clean package

for s in $SERVICES; do
  echo "==> docker build -t $s:1.0 ./$s"
  docker build -t "$s:1.0" "./$s"
done

echo "==> Images produites (TD 13 : comparer tailles et tags)"
docker images | grep -E "REPOSITORY|discovery-service|config-service|catalogue-service|commande-service|paiement-service|gateway-service"
