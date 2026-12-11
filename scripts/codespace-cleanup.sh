#!/usr/bin/env bash
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
REPO_ROOT="$(cd "$SCRIPT_DIR/.." && pwd)"

DRY_RUN=false
DOCKER_CACHE=false

usage() {
  cat <<'EOF'
Usage: scripts/codespace-cleanup.sh [--dry-run] [--docker-cache]

  --dry-run       Show planned cleanup without deleting anything
  --docker-cache  Also prune unused Docker BuildKit cache

This script never removes Docker volumes, running containers, Copilot session
state, source files, checkpoints, or Git data.
EOF
}

while (($#)); do
  case "$1" in
    --dry-run)
      DRY_RUN=true
      ;;
    --docker-cache)
      DOCKER_CACHE=true
      ;;
    -h|--help)
      usage
      exit 0
      ;;
    *)
      echo "Unknown argument: $1" >&2
      usage >&2
      exit 2
      ;;
  esac
  shift
done

bytes_in_kib() {
  df -Pk "$REPO_ROOT" | awk 'NR == 2 {print $4}'
}

format_kib() {
  local kib="$1"
  if ((kib >= 1048576)); then
    awk -v kib="$kib" 'BEGIN {printf "%.2f GiB", kib/1048576}'
  elif ((kib >= 1024)); then
    awk -v kib="$kib" 'BEGIN {printf "%.2f MiB", kib/1024}'
  else
    printf "%s KiB" "$kib"
  fi
}

remove_path() {
  local path="$1"
  if [[ -e "$path" || -L "$path" ]]; then
    if "$DRY_RUN"; then
      echo "DRY-RUN: would remove $path"
    else
      rm -rf -- "$path"
      echo "Removed $path"
    fi
  fi
}

before="$(bytes_in_kib)"

echo "Disk usage before cleanup:"
df -h "$REPO_ROOT"

for path in \
  "$REPO_ROOT/server/main/manager-web/node_modules" \
  "$REPO_ROOT/server/main/manager-web/dist" \
  "$REPO_ROOT/server/main/manager-api/target" \
  /tmp/xiaozhi-esp32-import \
  /tmp/xiaozhi-server-import \
  /tmp/node-compile-cache
do
  remove_path "$path"
done

for path in /tmp/stage07-*; do
  remove_path "$path"
done

while IFS= read -r -d '' path; do
  remove_path "$path"
done < <(find "$REPO_ROOT" -type d -name '__pycache__' -print0 2>/dev/null)

while IFS= read -r -d '' path; do
  remove_path "$path"
done < <(find "$REPO_ROOT" -type f -name '*.pyc' -print0 2>/dev/null)

if "$DOCKER_CACHE"; then
  if "$DRY_RUN"; then
    echo "DRY-RUN: would run docker builder prune -af"
  elif command -v docker >/dev/null 2>&1; then
    docker builder prune -af
  else
    echo "Docker CLI unavailable; Docker cache was not cleaned"
  fi
fi

after="$(bytes_in_kib)"
reclaimed=$((after - before))
if ((reclaimed < 0)); then
  reclaimed=0
fi

echo "Disk usage after cleanup:"
df -h "$REPO_ROOT"
echo "Reclaimed: $(format_kib "$reclaimed")"
