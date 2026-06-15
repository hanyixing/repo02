#!/usr/bin/env bash
# Build the prod jar and restart the service.
# Tests are intentionally skipped here (CI runs them); this script is for
# deploying a known-good revision to a host.
set -euo pipefail

APP_HOME="$(cd "$(dirname "$0")" && pwd)"
cd "$APP_HOME"

echo "[deploy] Building prod jar (tests skipped)..."
"$APP_HOME/mvnw" -B clean package -Pprod -DskipTests

echo "[deploy] Restarting service..."
"$APP_HOME/stop.sh" || true
"$APP_HOME/start.sh"

echo "[deploy] Done."
