#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
mkdir -p .runtime/native/lib
if [ ! -f .runtime/native/.extracted ];then
 if ! docker image inspect confluentinc/cp-kafka:7.6.1 >/dev/null 2>&1;then docker pull confluentinc/cp-kafka:7.6.1;fi
 cid=$(docker create confluentinc/cp-kafka:7.6.1)
 trap 'docker rm "$cid" >/dev/null' EXIT
 docker cp -L "$cid:/usr/share/java/kafka/." .runtime/native/lib/
 touch .runtime/native/.extracted
fi
cp scripts/log4j.properties .runtime/native/lib/log4j.properties
printf 'Distribution Kafka extraite dans .runtime/native/lib ; exécution par la JVM hôte.
'
