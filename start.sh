#!/bin/bash
# ===================================
# NiterForum - Start Script
# ===================================
# Usage: ./start.sh [profile]
# Example: ./start.sh prod

set -e

SCRIPT_DIR="$(cd "$(dirname "$0")" && pwd)"
APP_NAME="NiterForum"
JAR_FILE="${SCRIPT_DIR}/target/NiterForum.jar"
PID_FILE="${SCRIPT_DIR}/.app.pid"
LOG_DIR="${SCRIPT_DIR}/logs"
PROFILE="${1:-prod}"

# Colors
RED='\033[0;31m'
GREEN='\033[0;32m'
YELLOW='\033[1;33m'
NC='\033[0m' # No Color

log_info()  { echo -e "${GREEN}[INFO]${NC} $1"; }
log_warn()  { echo -e "${YELLOW}[WARN]${NC} $1"; }
log_error() { echo -e "${RED}[ERROR]${NC} $1"; }

# Check if already running
if [ -f "$PID_FILE" ]; then
    PID=$(cat "$PID_FILE")
    if kill -0 "$PID" 2>/dev/null; then
        log_error "Application is already running (PID: $PID)"
        exit 1
    else
        log_warn "Stale PID file found, removing"
        rm -f "$PID_FILE"
    fi
fi

# Check JAR exists
if [ ! -f "$JAR_FILE" ]; then
    log_error "JAR file not found: $JAR_FILE"
    log_info "Building application..."
    cd "$SCRIPT_DIR"
    mvn clean package -P"$PROFILE" -DskipTests -B
fi

# Create log directory
mkdir -p "$LOG_DIR"

# Load environment variables from .env if exists
if [ -f "${SCRIPT_DIR}/.env" ]; then
    log_info "Loading environment variables from .env"
    set -a
    source "${SCRIPT_DIR}/.env"
    set +a
fi

# JVM options
JAVA_OPTS="${JAVA_OPTS:--Xms256m -Xmx512m -XX:+UseG1GC -XX:+HeapDumpOnOutOfMemoryError}"

log_info "Starting ${APP_NAME} with profile: ${PROFILE}"
log_info "JAVA_OPTS: ${JAVA_OPTS}"

# Start application
nohup java ${JAVA_OPTS} \
    -jar "$JAR_FILE" \
    --spring.profiles.active="${PROFILE}" \
    > "${LOG_DIR}/startup.log" 2>&1 &

PID=$!
echo $PID > "$PID_FILE"

# Wait and check if started
log_info "Waiting for application to start (PID: $PID)..."
for i in $(seq 1 30); do
    sleep 2
    if ! kill -0 "$PID" 2>/dev/null; then
        log_error "Application failed to start. Check logs:"
        tail -20 "${LOG_DIR}/startup.log"
        rm -f "$PID_FILE"
        exit 1
    fi
    # Check if application is responding
    if curl -sf http://localhost:8080/ > /dev/null 2>&1; then
        log_info "${APP_NAME} started successfully (PID: $PID)"
        log_info "Profile: ${PROFILE}"
        log_info "Logs: ${LOG_DIR}/startup.log"
        exit 0
    fi
done

log_warn "Application is running (PID: $PID) but not yet responding on port 8080"
log_info "Check logs: tail -f ${LOG_DIR}/startup.log"
