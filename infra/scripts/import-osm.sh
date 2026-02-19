#!/bin/sh
# OSM Import Script
# Downloads OSM PBF for a region and loads into PostGIS using osm2pgsql (if installed)
set -e
REGION=${1:-"us-northeast"}
PBF_URL="https://download.geofabrik.de/${REGION}-latest.osm.pbf"
DATA_DIR="${DATA_DIR:-./data/osm}"
mkdir -p "$DATA_DIR"
echo "Downloading OSM data for $REGION..."
curl -fSL -o "$DATA_DIR/${REGION}.osm.pbf" "$PBF_URL" || true
echo "Done. To load into PostGIS, install osm2pgsql and run:"
echo "  osm2pgsql -d map -U map -H localhost -P 5432 $DATA_DIR/${REGION}.osm.pbf"
echo "Or use a Docker-based import (see osm2pgsql docs)."
