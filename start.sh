#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
mkdir -p .runtime
docker compose up -d --wait --wait-timeout 240
setsid java -XX:ActiveProcessorCount=2 -Xms64m -Xmx320m -jar target/page-event-analytics-1.0.0.jar >.runtime/application.log 2>&1 & echo $! >.runtime/application.pid
for i in $(seq 1 90);do if curl -fsS --max-time 5 http://localhost:8383/api/analytics >/dev/null 2>&1;then printf 'Application : http://localhost:8383\nKafka UI : http://localhost:9083\n';exit 0;fi;sleep 2;done
bash stop.sh
exit 1
