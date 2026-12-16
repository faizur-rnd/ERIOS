#!/usr/bin/env bash
set -euo pipefail

# ERIOS Blue-Green & Canary Traffic Controller
# Verifies readiness probes on the target pool before shifting traffic weights.

USAGE="Usage: $0 --target <blue|green> --weight <0-100> [--health-url <url>] [--conf <path>]"
TARGET=""
WEIGHT=""
HEALTH_URL=""
CONF_PATH="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)/nginx-canary-split.conf"

while [[ $# -gt 0 ]]; do
  case "$1" in
    --target) TARGET="$2"; shift 2 ;;
    --weight) WEIGHT="$2"; shift 2 ;;
    --health-url) HEALTH_URL="$2"; shift 2 ;;
    --conf) CONF_PATH="$2"; shift 2 ;;
    -h|--help) echo "$USAGE"; exit 0 ;;
    *) echo "Unknown option: $1"; echo "$USAGE"; exit 1 ;;
  esac
done

if [[ "$TARGET" != "blue" && "$TARGET" != "green" ]]; then
  echo "ERROR: --target must be 'blue' or 'green'" >&2
  exit 1
fi

if ! [[ "$WEIGHT" =~ ^[0-9]+$ ]] || (( WEIGHT < 0 || WEIGHT > 100 )); then
  echo "ERROR: --weight must be an integer between 0 and 100" >&2
  exit 1
fi

if [[ -n "$HEALTH_URL" ]]; then
  echo "[1/3] Verifying readiness probe at $HEALTH_URL..."
  HTTP_CODE=$(curl -s -o /dev/null -w "%{http_code}" --max-time 5 "$HEALTH_URL" || true)
  if [[ "$HTTP_CODE" != "200" ]]; then
    echo "ABORT: Readiness check failed with HTTP $HTTP_CODE; refusing traffic shift." >&2
    exit 2
  fi
fi

BLUE_PCT=$(( TARGET == "blue" ? WEIGHT : 100 - WEIGHT ))
GREEN_PCT=$(( 100 - BLUE_PCT ))

echo "[2/3] Updating traffic split -> blue=${BLUE_PCT}%, green=${GREEN_PCT}% in $CONF_PATH"
TMP_FILE="${CONF_PATH}.tmp"
awk -v blue="${BLUE_PCT}" -v green="${GREEN_PCT}" '
  BEGIN { in_split = 0 }
  /^split_clients / {
    print $0
    if (blue > 0) printf "    %d%% erios_backend_blue;\n", blue
    if (green > 0) printf "    * erios_backend_green;\n"
    in_split = 1
    next
  }
  in_split && /^}/ {
    print "}"
    in_split = 0
    next
  }
  !in_split { print $0 }
' "$CONF_PATH" > "$TMP_FILE"
mv "$TMP_FILE" "$CONF_PATH"

if command -v nginx >/dev/null 2>&1; then
  echo "[3/3] Testing Nginx config and performing zero-downtime reload..."
  nginx -t && nginx -s reload
else
  echo "[3/3] nginx binary not found locally; config file updated for container reload."
fi

echo "SUCCESS: Traffic shift applied cleanly."
