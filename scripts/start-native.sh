#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
bash scripts/install-native.sh
cat >.runtime/native/zookeeper.properties <<EOF
dataDir=$PWD/.runtime/native/zk-data
clientPort=22181
admin.enableServer=false
maxClientCnxns=30
EOF
cat >.runtime/native/server.properties <<EOF
broker.id=0
listeners=PLAINTEXT://127.0.0.1:29092
advertised.listeners=PLAINTEXT://localhost:29092
log.dirs=$PWD/.runtime/native/broker-data
zookeeper.connect=localhost:22181
offsets.topic.replication.factor=1
transaction.state.log.replication.factor=1
transaction.state.log.min.isr=1
group.initial.rebalance.delay.ms=0
EOF
setsid java -XX:ActiveProcessorCount=2 -Xms64m -Xmx128m -cp '.runtime/native/lib/*:.runtime/native/lib' org.apache.zookeeper.server.quorum.QuorumPeerMain .runtime/native/zookeeper.properties >.runtime/native-zookeeper.log 2>&1 & echo $! >.runtime/native-zookeeper.pid
sleep 4
setsid java -XX:ActiveProcessorCount=2 -Xms64m -Xmx256m -cp '.runtime/native/lib/*:.runtime/native/lib' kafka.Kafka .runtime/native/server.properties >.runtime/native-kafka.log 2>&1 & echo $! >.runtime/native-kafka.pid
for i in $(seq 1 60);do if java -Xmx96m -cp '.runtime/native/lib/*:.runtime/native/lib' kafka.admin.TopicCommand --bootstrap-server localhost:29092 --list >/dev/null 2>&1;then exit 0;fi;sleep 2;done
exit 1
