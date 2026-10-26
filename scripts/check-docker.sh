#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
mkdir -p verification
docker compose exec -T kafka kafka-topics --bootstrap-server kafka:29092 --create --if-not-exists --topic T1 --partitions 1 --replication-factor 1
printf 'Majda Ait Lamouden — Kafka Docker\nZooKeeper et Kafka : validation Docker\n' | docker compose exec -T kafka kafka-console-producer --bootstrap-server kafka:29092 --topic T1
docker compose exec -T kafka kafka-console-consumer --bootstrap-server kafka:29092 --topic T1 --from-beginning --max-messages 2 --timeout-ms 20000 >verification/docker-console.txt 2>&1
grep -q 'Majda Ait Lamouden' verification/docker-console.txt
cat verification/docker-console.txt
