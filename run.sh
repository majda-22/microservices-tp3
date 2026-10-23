#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
mvn clean verify
exec java -jar target/page-event-analytics-1.0.0.jar --server.port=8383
