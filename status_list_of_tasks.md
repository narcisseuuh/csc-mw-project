
Here follows the list of tasks, organised by milestone.

In this list, please tick the box to explicitly indicate which tasks have been completed:
- [] for not completed,
- [X] for completed.

Milestone 1:
- [x] ▢ REST: Use cases “create a user”, “create a social network”, and
        “post a message”.
- [x] ◇ REST: The other use cases, which are implemented in the
        skeleton.
- [x] ▢ REST: A JUnit unitary test class that demonstrates a client
        calling the application's endpoints (use cases) via REST.

Milestone 2:
- [x] ▢ AMQP: Use cases “add an anomaly detection type” and “perform
        anomaly detection for a new message”.
- [x] ▢ AMQP: Forward an incident to the administrators.
- [x] ◇ AMQP: Integrate the MiniSocs Frontend microservice with the
        Anomaly Detection microservice.
- [x] ▢ AMPQ: Integration test exercising only the Anomaly Detector
        microservice (events consumption and production)
- [x] ◇ AMPQ: Integration test exercising the communication between the
        MiniSocs Frontend and the Anomaly Detection microservices.

Milestone 3:
- [x] ▢ SSE: Use case “add consumer for new messages” of the MiniSocs
        Frontend microservice.
- [x] ◇ SSE: Use case “add consumer for moderation requests” of the
        MiniSocs Frontend microservice.
- [x] ▢ SSE: A JUnit unitary test class that demonstrates a client
        receiving new messages via SSE.
- [x] ◇ SSE: A JUnit unitary test class that demonstrates a client
        receiving moderation requests via SSE.

Milestone 4:
- [x] ▢ ORM: Store the incidents in a database
- [x] ▢ ORM: A JUnit unitary test class that demonstrates the storage of incidents
- [x] ▢ ORM: The Anomaly Detection microservice with incident storage

Milestone 5:
- [x] ▢ P&A: MiniSocs Frontend microservice, driven port adapter for
        notifying (new messages...)
- [x] ▢ P&A: MiniSocs Frontend microservice, driven port adapter for
        detecting anomalies
- [x] ▢ P&A: MiniSocs Frontend microservice, driving port adapter for
        requesting the microservice
- [x] ▢ P&A: MiniSocs Frontend microservice, starting and configuring
- [x] ◇ P&A: Anomaly Detection microservice, driven port adapter for
        alerting the administrators
- [x] ◇ P&A: Anomaly Detection microservice, driven port adapter for
        storing incidents
- [x] ◇ P&A: Anomaly Detection microservice, driving port adapter for
        detecting anomalies
- [x] ◇ P&A: Anomaly Detection microservice, starting and configuring

Milestone 6:
- [x] ▢ Client library of the MiniSocs Frontend microservice
- [x] ▢ System test
- [] ◇ Client library of the Anomaly Detection microservice
