#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
for name in native-kafka native-zookeeper;do f=".runtime/$name.pid";if [ -f "$f" ];then kill "$(cat "$f")" 2>/dev/null || true;rm -f "$f";fi;done
