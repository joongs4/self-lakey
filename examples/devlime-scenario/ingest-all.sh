#!/usr/bin/env bash
set -euo pipefail

BASE_URL="${1:-http://localhost:8080}"
DIR="$(cd "$(dirname "$0")" && pwd)"

echo "[1/4] ingest scenario events"
for f in "$DIR"/[0-9][0-9]-*.json; do
  echo "==> $(basename "$f")"
  curl -sS -X POST "${BASE_URL}/api/v1/raw-events/:ingest" \
    -H 'Content-Type: application/json' \
    --data @"$f"
  echo

done

echo "[2/4] run refiner once"
curl -sS -X POST "${BASE_URL}/api/v1/debug/refiner:run-once"
echo

echo "[3/4] state"
curl -sS "${BASE_URL}/api/v1/raw-events/state"
echo

echo "[4/4] latest transformed data"
echo "--- timelines ---"
curl -sS "${BASE_URL}/api/v1/debug/timelines?limit=50"
echo

echo "--- profiles ---"
curl -sS "${BASE_URL}/api/v1/debug/profiles?limit=20"
echo
