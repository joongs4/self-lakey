#!/usr/bin/env bash
set -euo pipefail

BASE_URL="${1:-http://localhost:8080}"

for f in "$(dirname "$0")"/[0-9][0-9]-*.json; do
  echo "==> ingest: $(basename "$f")"
  curl -sS -X POST "${BASE_URL}/api/v1/raw-events/:ingest" \
    -H 'Content-Type: application/json' \
    --data @"$f"
  echo

done

echo "==> state"
curl -sS "${BASE_URL}/api/v1/raw-events/state"
echo

echo "==> run refiner once"
curl -sS -X POST "${BASE_URL}/api/v1/debug/refiner:run-once"
echo

echo "==> latest raw events"
curl -sS "${BASE_URL}/api/v1/debug/raw-events?limit=20"
echo

echo "==> latest timelines"
curl -sS "${BASE_URL}/api/v1/debug/timelines?limit=20"
echo

echo "==> latest profiles"
curl -sS "${BASE_URL}/api/v1/debug/profiles?limit=20"
echo
