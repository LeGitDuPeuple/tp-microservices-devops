#!/usr/bin/env bash
# TD2 phase 5 : rendre les 6 images du TD1 accessibles a Minikube.
# Minikube a son propre moteur de conteneurs : il ne voit pas les images du Docker de l'hote.
# Prerequis : images construites (./scripts/build-images.sh).
set -euo pipefail
for s in discovery-service config-service catalogue-service commande-service paiement-service gateway-service; do
  echo "==> minikube image load $s:1.0"
  minikube image load "$s:1.0"
done
echo "==> Images disponibles dans Minikube"
minikube image ls | grep -E "service:1.0" || true
