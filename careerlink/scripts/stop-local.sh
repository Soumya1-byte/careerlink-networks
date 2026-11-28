#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"

if [[ ! -d "$ROOT_DIR/.run-pids" ]]; then
  echo "No PID directory found."
  exit 0
fi

TARGET_SERVICE="${1:-all}"

if [[ "$TARGET_SERVICE" == "all" ]]; then
  for pid_file in "$ROOT_DIR"/.run-pids/*.pid; do
    [[ -e "$pid_file" ]] || continue
    pid="$(cat "$pid_file")"
    name="$(basename "$pid_file" .pid)"
    if kill -0 "$pid" >/dev/null 2>&1; then
      echo "Stopping $name ($pid)"
      kill "$pid" 2>/dev/null || true
    fi
    rm -f "$pid_file"
  done
else
  pid_file="$ROOT_DIR/.run-pids/$TARGET_SERVICE.pid"
  if [[ -f "$pid_file" ]]; then
    pid="$(cat "$pid_file")"
    if kill -0 "$pid" >/dev/null 2>&1; then
      echo "Stopping $TARGET_SERVICE ($pid)"
      kill "$pid" 2>/dev/null || true
    fi
    rm -f "$pid_file"
  else
    echo "No running PID file found for $TARGET_SERVICE"
  fi
fi
