#!/usr/bin/env bash
# Arrete et supprime les conteneurs lances par run-individual.sh (les volumes sont conserves).
for c in gateway-service catalogue-service commande-service paiement-service \
         catalogue-db commande-db paiement-db config-service discovery-service; do
  docker rm -f "$c" >/dev/null 2>&1 && echo "supprime : $c"
done
docker network rm univ-net-manual >/dev/null 2>&1 && echo "reseau univ-net-manual supprime"
true
