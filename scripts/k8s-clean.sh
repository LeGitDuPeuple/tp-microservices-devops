#!/usr/bin/env bash
# TD2 phase 12 : suppression des ressources du TD en CONSERVANT les donnees (les PVC ne sont pas supprimes),
# puis arret de Minikube. Pour tout supprimer, y compris les donnees : kubectl delete -f k8s/
set -euo pipefail
cd "$(dirname "$0")/.."

for f in k8s/*.yaml; do
  case "$f" in
    *-pvc.yaml) echo "   conserve : $f" ;;
    *) kubectl delete -f "$f" --ignore-not-found ;;
  esac
done

kubectl get pvc
minikube stop
