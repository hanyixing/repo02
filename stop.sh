#!/usr/bin/env bash
# Stop the running NiterForum process started by start.sh.
set -euo pipefail

APP_NAME="NiterForum"
APP_HOME="$(cd "$(dirname "$0")" && pwd)"
PID_FILE="$APP_HOME/${APP_NAME}.pid"

if [ ! -f "$PID_FILE" ]; then
  echo "[stop] No PID file; nothing to stop."
  exit 0
fi

PID="$(cat "$PID_FILE")"
if kill -0 "$PID" 2>/dev/null; then
  echo "[stop] Stopping $APP_NAME (PID $PID)..."
  kill "$PID"
  for _ in $(seq 1 15); do
    kill -0 "$PID" 2>/dev/null || break
    sleep 1
  done
  if kill -0 "$PID" 2>/dev/null; then
    echo "[stop] Did not exit gracefully, sending SIGKILL."
    kill -9 "$PID" 2>/dev/null || true
  fi
fi

rm -f "$PID_FILE"
echo "[stop] Stopped."
