#!/bin/bash
# ===================================
# NiterForum - Stop Script
# ===================================
# Usage: ./stop.sh

set -e

SCRIPT_DIR="$(cd "$(dirname "$0")" && pwd)"
APP_NAME="NiterForum"
PID_FILE="${SCRIPT_DIR}/.app.pid"
GRACEFUL_TIMEOUT=30

# Colors
RED='\033[0;31m'
GREEN='\033[0;32m'
YELLOW='\033[1;33m'
NC='\033[0m'

log_info()  { echo -e "${GREEN}[INFO]${NC} $1"; }
log_warn()  { echo -e "${YELLOW}[WARN]${NC} $1"; }
log_error() { echo -e "${RED}[ERROR]${NC} $1"; }

# Check PID file
if [ ! -f "$PID_FILE" ]; then
    log_warn "PID file not found. Application may not be running."

    # Try to find by process name
    PID=$(pgrep -f "NiterForum.jar" 2>/dev/null || true)
    if [ -z "$PID" ]; then
        log_info "No running ${APP_NAME} process found."
        exit 0
    fi
    log_info "Found ${APP_NAME} process by name (PID: $PID)"
else
    PID=$(cat "$PID_FILE")
fi

# Check if process exists
if ! kill -0 "$PID" 2>/dev/null; then
    log_warn "Process $PID is not running."
    rm -f "$PID_FILE"
    exit 0
fi

log_info "Stopping ${APP_NAME} (PID: $PID)..."

# Graceful shutdown (SIGTERM)
kill "$PID"

# Wait for graceful shutdown
for i in $(seq 1 $GRACEFUL_TIMEOUT); do
    if ! kill -0 "$PID" 2>/dev/null; then
        log_info "${APP_NAME} stopped gracefully."
        rm -f "$PID_FILE"
        exit 0
    fi
    sleep 1
done

# Force kill if still running
log_warn "Graceful shutdown timed out after ${GRACEFUL_TIMEOUT}s. Force killing..."
kill -9 "$PID" 2>/dev/null || true
rm -f "$PID_FILE"
log_info "${APP_NAME} force stopped."
