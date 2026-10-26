#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
if [ -f .runtime/application.pid ];then kill "$(cat .runtime/application.pid)" 2>/dev/null || true;rm -f .runtime/application.pid;fi
bash scripts/stop-native.sh
docker compose down
