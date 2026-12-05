#!/usr/bin/env bash
# Scenario de test complet A TRAVERS LA GATEWAY (port 9000) :
# produit -> commande (appel Feign vers catalogue) -> paiement (appel Feign vers commande).
set -euo pipefail
GW=${GW:-http://localhost:9000}

echo "==> Creation d'un produit"
curl -s -X POST "$GW/api/v1/produits" -H "Content-Type: application/json" \
  -d '{"nom":"Clavier mecanique","description":"Switches rouges","prix":79.9,"quantiteStock":15}'; echo

echo "==> Liste des produits"
curl -s "$GW/api/v1/produits"; echo

echo "==> Creation d'une commande (2 x produit 1)"
curl -s -X POST "$GW/api/v1/commandes" -H "Content-Type: application/json" \
  -d '{"lignes":[{"produitId":1,"quantite":2}]}'; echo

echo "==> Paiement de la commande 1"
curl -s -X POST "$GW/api/v1/paiements" -H "Content-Type: application/json" \
  -d '{"commandeId":1,"modePaiement":"CARTE_BANCAIRE"}'; echo

echo "==> Validation : produit invalide (doit renvoyer 400)"
curl -s -X POST "$GW/api/v1/produits" -H "Content-Type: application/json" \
  -d '{"nom":"","prix":-5}'; echo

echo "==> Ressource inexistante (doit renvoyer 404)"
curl -s "$GW/api/v1/produits/9999"; echo
