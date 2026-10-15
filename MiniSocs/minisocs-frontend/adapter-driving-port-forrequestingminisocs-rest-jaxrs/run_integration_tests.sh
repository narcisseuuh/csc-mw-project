#!/bin/bash

set -o pipefail

# killall java # to think about the possibility of processes from old executions!

SCRIPT_DIR="$(cd "$(dirname "$0")" && pwd)"
MINISOCS_ROOT="$(cd "$SCRIPT_DIR/.." && pwd)"
ANOMALY_ROOT="$(cd "$MINISOCS_ROOT/../anomaly-detection" && pwd)"
cd "$SCRIPT_DIR"
export CLIENTMINISOCS="$SCRIPT_DIR"

# start the rabbitmq server
if netstat -nlp 2> /dev/null | grep -q "5672"; then
    podman stop rabbitmq
    podman rm rabbitmq
fi
sleep 1
podman run -itd --name rabbitmq -p 5672:5672 -p 15672:15672 docker.io/library/rabbitmq:4.1.4-management
sleep 5

# start the Anomaly Detection microservice

# kill a previous microservice
pkill -f anomalydetection.startup.MainAnomalyDetection

(cd "$ANOMALY_ROOT/hexagon" && sh start_derby_database.sh localhost 1621)
sleep 5

# start the microservice
"$ANOMALY_ROOT/startup/start_anomalydetection.sh" "localhost"
sleep 3

# start the MiniSocs frontend / application
procNumber="$(lsof -t -i tcp:8083)"
if [ -n "$procNumber" ]; then
    echo "There is an old application running; remove proc $procNumber"
    kill -9 "$procNumber"
fi
procNumber="$(lsof -t -i tcp:8084)"
if [ -n "$procNumber" ]; then
    echo "There is an old application running; remove proc $procNumber"
    kill -9 "$procNumber"
fi

mvn failsafe:integration-test failsafe:verify
result=$?

(cd "$ANOMALY_ROOT/hexagon" && sh stop_derby_database.sh localhost 1621)

if ! [ "$result" = 0 ]; then
    echo -e "\033[0;31mSome problems in the integration tests... Do not continue.\033[0m"
    exit 1
fi

# kill the minisocs frontend
# start the MiniSocs frontend / application
procNumber="$(lsof -t -i tcp:8083)"
if [ -n "$procNumber" ]; then
    echo "removing the application in proc $procNumber"
    kill -9 "$procNumber"
fi
procNumber="$(lsof -t -i tcp:8084)"
if [ -n "$procNumber" ]; then
    echo "removing the application in proc $procNumber"
    kill -9 "$procNumber"
fi

# kill the anomaly detection microservice
pkill -f anomalydetection.startup.MainAnomalyDetection

# stop the rabbitmq server
podman stop rabbitmq
podman rm rabbitmq

if ! [ "$result" = 0 ]; then
    echo -e "\033[0;31mSome problems in the integration tests.\033[0m"
    exit 1
fi

exit 0
