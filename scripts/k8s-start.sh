#!/usr/bin/env bash
# TD2 phases 3 et 4 : creation du cluster Minikube (driver Docker) et activation des addons.
set -euo pipefail

# 6 JVM + 3 PostgreSQL : la memoire par defaut de Minikube (environ 2 Go) ne suffit pas.
MEMORY=${MEMORY:-7g}
CPUS=${CPUS:-4}

echo "==> minikube start --driver=docker --memory=$MEMORY --cpus=$CPUS"
minikube start --driver=docker --memory="$MEMORY" --cpus="$CPUS"

echo "==> Etat du noeud et des Pods systeme"
kubectl get nodes
kubectl get pods -A

echo "==> Addons : dashboard (phase 4), ingress (phase 10), metrics-server (utilisation CPU/RAM dans le Dashboard)"
minikube addons enable dashboard
minikube addons enable metrics-server
minikube addons enable ingress

echo "Ouvrir le Dashboard : minikube dashboard   (ou minikube dashboard --url)"
