#!/bin/bash
# ===================================
# NiterForum - Deploy Script
# ===================================
# Usage: ./deploy.sh [profile]
# Example: ./deploy.sh prod
#
# This script:
#   1. Pulls latest code (optional)
#   2. Builds the application
#   3. Stops the running instance
#   4. Backs up current JAR
#   5. Starts the new version
#   6. Verifies health

set -e

SCRIPT_DIR="$(cd "$(dirname "$0")" && pwd)"
APP_NAME="NiterForum"
PROFILE="${1:-prod}"
JAR_FILE="${SCRIPT_DIR}/target/NiterForum.jar"
BACKUP_DIR="${SCRIPT_DIR}/backups"
LOG_DIR="${SCRIPT_DIR}/logs"
TIMESTAMP=$(date +%Y%m%d_%H%M%S)

# Colors
RED='\033[0;31m'
GREEN='\033[0;32m'
YELLOW='\033[1;33m'
BLUE='\033[0;34m'
NC='\033[0m'

log_info()  { echo -e "${GREEN}[INFO]${NC} $1"; }
log_warn()  { echo -e "${YELLOW}[WARN]${NC} $1"; }
log_error() { echo -e "${RED}[ERROR]${NC} $1"; }
log_step()  { echo -e "${BLUE}[STEP]${NC} $1"; }

echo "============================================="
echo "  ${APP_NAME} Deployment"
echo "  Profile: ${PROFILE}"
echo "  Time:    ${TIMESTAMP}"
echo "============================================="

# Step 1: Build
log_step "Building application..."
cd "$SCRIPT_DIR"
mvn clean package -P"$PROFILE" -DskipTests -B
if [ $? -ne 0 ]; then
    log_error "Build failed! Deployment aborted."
    exit 1
fi
log_info "Build successful."

# Step 2: Backup current JAR
if [ -f "$JAR_FILE" ]; then
    log_step "Backing up current JAR..."
    mkdir -p "$BACKUP_DIR"
    cp "$JAR_FILE" "${BACKUP_DIR}/NiterForum_${TIMESTAMP}.jar"
    log_info "Backup created: NiterForum_${TIMESTAMP}.jar"
fi

# Step 3: Stop running instance
log_step "Stopping current instance..."
if [ -f "${SCRIPT_DIR}/stop.sh" ]; then
    bash "${SCRIPT_DIR}/stop.sh" || log_warn "Stop script returned non-zero (may not have been running)"
else
    log_warn "stop.sh not found, skipping stop"
fi

# Step 4: Start new instance
log_step "Starting new instance..."
bash "${SCRIPT_DIR}/start.sh" "$PROFILE"

# Step 5: Health check
log_step "Running health check..."
for i in $(seq 1 15); do
    sleep 2
    HTTP_CODE=$(curl -s -o /dev/null -w "%{http_code}" http://localhost:8080/ 2>/dev/null || echo "000")
    if [ "$HTTP_CODE" = "200" ] || [ "$HTTP_CODE" = "302" ]; then
        log_info "Health check passed! (HTTP $HTTP_CODE)"
        echo ""
        log_info "============================================="
        log_info "  Deployment successful!"
        log_info "  Profile: ${PROFILE}"
        log_info "  URL:     http://localhost:8080/"
        log_info "============================================="
        exit 0
    fi
done

log_error "Health check failed after 30 seconds."
log_warn "The application may still be starting. Check logs:"
log_warn "  tail -f ${LOG_DIR}/startup.log"

# Rollback option
if [ -d "$BACKUP_DIR" ]; then
    LATEST_BACKUP=$(ls -t "${BACKUP_DIR}"/*.jar 2>/dev/null | head -1)
    if [ -n "$LATEST_BACKUP" ]; then
        log_warn "To rollback, run:"
        log_warn "  ./stop.sh && cp ${LATEST_BACKUP} ${JAR_FILE} && ./start.sh ${PROFILE}"
    fi
fi
exit 1
