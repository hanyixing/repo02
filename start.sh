#!/usr/bin/env bash
# Start NiterForum in the background from the packaged fat jar.
# Honours JAVA_OPTS and SPRING_PROFILES_ACTIVE (defaults to prod).
set -euo pipefail

APP_NAME="NiterForum"
APP_HOME="$(cd "$(dirname "$0")" && pwd)"
JAR="$(ls "$APP_HOME"/target/${APP_NAME}-*.jar 2>/dev/null | head -n 1)"
PID_FILE="$APP_HOME/${APP_NAME}.pid"
LOG_DIR="$APP_HOME/logs"
PROFILE="${SPRING_PROFILES_ACTIVE:-prod}"

if [ -z "$JAR" ]; then
  echo "[start] No jar in target/. Run ./deploy.sh (or mvn package -Pprod -DskipTests) first." >&2
  exit 1
fi

if [ -f "$PID_FILE" ] && kill -0 "$(cat "$PID_FILE")" 2>/dev/null; then
  echo "[start] $APP_NAME already running (PID $(cat "$PID_FILE"))."
  exit 0
fi

mkdir -p "$LOG_DIR"
echo "[start] Starting $APP_NAME ($(basename "$JAR")) with profile '$PROFILE'..."
# shellcheck disable=SC2086
nohup java ${JAVA_OPTS:-} -jar "$JAR" --spring.profiles.active="$PROFILE" \
  > "$LOG_DIR/startup.log" 2>&1 &
echo $! > "$PID_FILE"
echo "[start] Started. PID $(cat "$PID_FILE"). Logs: $LOG_DIR/startup.log"
