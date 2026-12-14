#!/usr/bin/env bash
# TD2 phases 9 et 10 : tests des 3 routes a travers la Gateway, via un port-forward temporaire.
set -euo pipefail
cd "$(dirname "$0")/.."

kubectl port-forward svc/gateway-service 9000:9000 >/tmp/port-forward.log 2>&1 &
PF=$!
trap 'kill $PF 2>/dev/null' EXIT
sleep 3

GW=http://localhost:9000 ./scripts/test-api.sh
