#!/usr/bin/env bash
# TD2 phase 9 : deploiement de tous les manifests puis attente de l'etat Ready reel.
set -euo pipefail
cd "$(dirname "$0")/.."

echo "==> kubectl apply -f k8s/"
kubectl apply -f k8s/

echo "==> Attente des Deployments (l'ordre d'application des YAML ne garantit pas l'etat Ready)"
kubectl wait --for=condition=Available deployment --all --timeout=900s

kubectl get deployments
kubectl get pods -o wide
kubectl get svc
kubectl get pvc
