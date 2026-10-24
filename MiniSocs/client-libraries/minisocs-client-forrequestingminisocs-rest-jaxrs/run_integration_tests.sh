#!/bin/bash

# killall java # to think about the possibility of processes from old executions!

export CLIENTMINISOCS=${PWD}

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
pkill -f 'anomalydetection.startup.MainAnomalyDetection localhost$' || true
# start the microservice
../../anomaly-detection/startup/start_anomalydetection.sh "localhost"
sleep 3

# start the MiniSocs frontend / application
procNumber="$(lsof -t -i tcp:8085)"
if [ -n "$procNumber" ]; then
    echo "There is an old application running; remove proc $procNumber"
    kill -9 "$procNumber"
fi
procNumber="$(lsof -t -i tcp:8084)"
if [ -n "$procNumber" ]; then
    echo "There is an old application running; remove proc $procNumber"
    kill -9 "$procNumber"
fi

cd $CLIENTMINISOCS/../../minisocs-frontend/startup/
./start_minisocs.sh "http://localhost:8085/MyServer" "http://localhost:8084/MySseServer" "localhost"
sleep 5

cd $CLIENTMINISOCS/../../client-libraries/minisocs-client-forrequestingminisocs-rest-jaxrs/
mvn failsafe:integration-test failsafe:verify
result=$?
if ! [ "$result" = 0 ]; then
    echo -e "\033[0;31mSome problems in the integration tests... Do not continue.\033[0m"
    pkill -f 'minisocs.startup.MainMiniSocs http://localhost:8085/MyServer' || true
    pkill -f 'anomalydetection.startup.MainAnomalyDetection localhost$' || true
    exit 1
fi

# kill the minisocs frontend
# start the MiniSocs frontend / application
procNumber="$(lsof -t -i tcp:8085)"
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
pkill -f 'anomalydetection.startup.MainAnomalyDetection localhost$'

# stop the rabbitmq server
podman stop rabbitmq
podman rm rabbitmq

if ! [ "$result" = 0 ]; then
    echo -e "\033[0;31mSome problems in the integration tests.\033[0m"
    exit 1
fi

exit 0

