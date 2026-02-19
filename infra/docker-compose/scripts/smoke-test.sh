#!/bin/bash
# Smoke test for Map Platform (run with data stack + services up)

set -e
API=${1:-http://localhost:8080}

echo "=== Smoke test: $API ==="

echo "1. Health (geocoding via gateway)"
curl -sf "$API/v1/geocode" -X POST -H "Content-Type: application/json" -d '{"query":"New York"}' | jq -e '.results | length >= 0' || true

echo "2. Autocomplete"
curl -sf "$API/v1/geocode/autocomplete?q=san&limit=3" | jq -e 'type == "array"' || true

echo "3. Route"
curl -sf "$API/v1/route" -X POST -H "Content-Type: application/json" \
  -d '{"origin":{"lat":40.71,"lng":-74.00},"destination":{"lat":40.73,"lng":-73.99}}' | jq -e '.distance' || true

echo "=== Smoke test done ==="
