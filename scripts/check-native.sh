#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
mkdir -p verification
java -Xmx96m -cp '.runtime/native/lib/*:.runtime/native/lib' kafka.admin.TopicCommand --bootstrap-server localhost:29092 --create --if-not-exists --topic T1 --partitions 1 --replication-factor 1
printf 'Majda Ait Lamouden — Kafka natif
ZooKeeper et Kafka : validation native
' | java -Xmx96m -cp '.runtime/native/lib/*:.runtime/native/lib' kafka.tools.ConsoleProducer --bootstrap-server localhost:29092 --topic T1
java -Xmx96m -cp '.runtime/native/lib/*:.runtime/native/lib' kafka.tools.ConsoleConsumer --bootstrap-server localhost:29092 --topic T1 --from-beginning --max-messages 2 --timeout-ms 20000 > verification/native-console.txt 2>.runtime/native-consumer.log
grep -q 'Majda Ait Lamouden' verification/native-console.txt
cat verification/native-console.txt
