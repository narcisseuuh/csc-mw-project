#!/bin/bash

# start the rabbitmq server
if netstat -nlp 2> /dev/null | grep -q "5672"; then
    podman stop rabbitmq
    podman rm rabbitmq
fi
sleep 1
podman run -itd --name rabbitmq -p 5672:5672 -p 15672:15672 docker.io/library/rabbitmq:4.1.4-management
sleep 5

# start Derby database server
if netstat -nlp 2> /dev/null | grep -q "1621"; then
    (cd ../hexagon; ./stop_derby_database.sh localhost 1621)
fi
sleep 1
(cd ../hexagon; ./start_derby_database.sh localhost 1621)
sleep 5

mvn failsafe:integration-test failsafe:verify
result=$?

# stop Derby database server
(cd ../hexagon; ./stop_derby_database.sh localhost 1621)

# stop the rabbitmq server
podman stop rabbitmq
podman rm rabbitmq

if ! [ "$result" = 0 ]; then
    echo -e "\033[0;31mSome problems in the integration tests.\033[0m"
    exit 1
fi

exit 0
