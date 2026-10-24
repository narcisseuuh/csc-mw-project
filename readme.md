# CSC5002 Micro-project

N.B.: please, conform to the MarkDown format: See 

## Getting started

If you want a copy of the skeleton before starting programming, we
suggest that you copy the `MiniSocs` directory, e.g. into
`MiniSocs-skeleton`:

```
# copy
$ cp -r MiniSocs MiniSocs-skeleton
# git version management
$ git add MiniSocs-skeleton
$ git commit -m "copy of the skeleton before starting programming"
$ git push origin main
```

If you also want to browse in the same IDE (we favor Eclipse) the two
versions, we suggest that you change the artefats identifiers in the
Maven `pom.xml` files:

```
# list all the files to modify
$ find MiniSocs-skeleton/ -name "pom.xml"
MiniSocs-skeleton/minisocs-frontend/startup/pom.xml
MiniSocs-skeleton/minisocs-frontend/hexagon/pom.xml
MiniSocs-skeleton/minisocs-frontend/pom.xml
MiniSocs-skeleton/minisocs-frontend/common-api/pom.xml
MiniSocs-skeleton/pom.xml
# change artefactId in pom.xml (we favor emacs)
$ find MiniSocs/ -name "pom.xml" -exec emacs {} \;
# replace every occurrence of '<artifactId>minisocs-' by '<artifactId>minisocs-skeleton-'
```

Before launching your IDE (we favor Eclipse), we suggest that you build
the software:

```
# The first execution of the following command may take some time:
# This is due to the download of many JAR archives in your local Maven
# repository ~/.m2/repository
$ mvn clean install
```

Now, start programming: opening the IDE, etc. with the MiniSocs
Frontend microservice in directory `MiniSocs/minisocs-frontend/`: See
the [`readme.md`](./MiniSocs/minisocs-frontend/readme.md) file with
the presentation of the MiniSocs application.


## Comments and Status of the project

Teachers' note: In this section, you write the comments for the review
and the evaluation of your work. For instance, you detail precisely
the status of project, i.e. your progress on the project in the form
of a task list (as proposed in the Labs).

- TP02: REST for microservice MiniSocs Frontend
  setting up an abstract resource base class and inheritant resources
  for health-check, users, social networks and messages as REST endpoints.

  | Use case | URI path | Resource class | HTTP method | Inputs | Outputs |
  | --- | --- | --- | --- | --- | --- |
  | / | `/isready` | `ReadyResource` | GET | / | `isready` |
  | create a user | `/user/add` | `UserResource` | POST | `AddUserCommand` as body | / |
  | create a social network | `/socialnetwork/create` | `SocialNetworkResource` | POST | `CreateSocialNetworkCommand` as body | / |
  | post a message | `/participation/post` | `ParticipationResource` | PUT | `PostMessageCommand` as body | / |

  These endpoints are tested with a mock server set up on `TestRESTAdapter.java`.
- TP02 BONUS: REST for microservice MiniSocs Frontend
  setting up extra endpoints from existing resources
  for listing of social networks/users/members/
  moderators; for adding members to a social network;
  for closing a user account or a social network; and
  for reading/moderation over social network messages
  as REST endpoints.

  | Use case | URI path | Resource class | HTTP method | Inputs | Outputs |
  | --- | --- | --- | --- | --- | --- |
  | read latest messages | `/participation/{socialnetwork}/read` | `ParticipationResource` | POST | `socialnetwork` path parameter; user pseudo as body | `NewMessages` |
  | moderate a message | `/participation/{socialnetwork}/moderate` | `ParticipationResource` | POST | `socialnetwork` path parameter; `ModerateMessageCommand` as body | / |
  | list users | `/user/list` | `UserResource` | GET | / | `UserListBean` |
  | deactivate a user account | `/user/{pseudo}/deactivate` | `UserResource` | DELETE | `pseudo` path parameter | / |
  | list social networks | `/socialnetwork/list` | `SocialNetworkResource` | GET | / | `SocialNetworkListBean` |
  | close a social network | `/socialnetwork/{socialnetwork}/close` | `SocialNetworkResource` | DELETE | `socialnetwork` path parameter; moderator `pseudo` query parameter | / |
  | list social network members | `/socialnetwork/{socialnetwork}/members` | `SocialNetworkResource` | GET | `socialnetwork` path parameter | `UserListBean` |
  | list social network moderators | `/socialnetwork/{socialnetwork}/moderators` | `SocialNetworkResource` | GET | `socialnetwork` path parameter | `UserListBean` |
  | add a member to a social network | `/socialnetwork/{socialnetwork}/add_member` | `SocialNetworkResource` | PUT | `socialnetwork` path parameter; moderator `pseudo` query parameter; member pseudo as body | / |

  These endpoints are tested with a mock server set up on `TestRESTAdapter.java`.

- TP03: AMQP for linking microservices MiniSocs Frontend and Anomaly Detection
  Setting up a producer and a consumer sending/receiving AddNewMessageAndDetectAnomalyEvent
  and AddAnomalyDetectionEvent. Exchanging with topic type producer.consumer.eventname.
  Instantiating a dialog between producer and consumer in MainAnomalyDetection.java.
  Setting up integration test for this pipeline in AnomalyDetectionIT.java to make sure
  the consumer properly receives events and also properly forwards AnomalyDetectionEvents
  to the administrators.

- TP03 BONUS: Integrating the MiniSocs Frontend microservice with the Anomaly Detection microservice.
  Setting up integration between the MiniSocs Frontend and the Anomaly Detection Service
  by injecting a new adapter (see AMQPAnomalyDetectionProducer.java) to MiniSocs and adding a
  new endpoint to the API (`/anomaly/add`) which forwards the command as an event to the
  Anomaly Detection microservice. This integration is tested in TestRESTAccessAnomalyEventIT.java
  by adding a new anomaly detector, and then trying to trigger it through sending a message with
  inappropriate content.

  | Use case | URI path | Resource class | HTTP method | Inputs | Outputs |
  | --- | --- | --- | --- | --- | --- |
  | adds a type of anomalies for a detection target. | `/anomaly/add` | `AnomalyDetectionResource.java` | PUT | `AddAnomalyDetectionCommand` as body | / |

- TP04: SSE for notifications of the MiniSocs Frontend microservice
  replacing the Java Flow API notification adapter with an SSE adapter while
  keeping the functional code independent from the notification middleware.
  The SSE server creates broadcasters for each social network and sends new
  message notifications to clients through persistent event-stream connections.

  | Use case | URI path | Resource class | HTTP method | Inputs | Outputs |
  | --- | --- | --- | --- | --- | --- |
  | / | `/isready` | `ReadyResource` | GET | / | `isready` |
  | create SSE infrastructure for a social network | `/notification/create` | `NotificationResource` | POST | `snname` as query parameter | / |
  | register for new messages | `/notification/register` | `NotificationResource` | GET | `snname` and `strategy` as query parameters | `text/event-stream` |

  These endpoints are tested in `TestSSEAdapter.java` with the REST adapter also set up.

- TP04 BONUS: SSE for moderation request notifications
  adding the SSE registration endpoint for moderators and broadcasting
  moderation requests to the connected clients.

  | Use case | URI path | Resource class | HTTP method | Inputs | Outputs |
  | --- | --- | --- | --- | --- | --- |
  | register for moderation requests | `/notification/registermoderator` | `NotificationResource` | GET | `snname`  as query parameter | `text/event-stream` |

  This new endpoint is also tested in `TestSSEAdapter.java`.

- TP05: ORM Persistence for microservice Anomaly Detection
  adding an ORM for persistent storage of incidents. Setting up JUnit testing
  for the adapter, integrating it into the anomaly detection façade and setting up
  an extra integration test to ensure correct triggering of database writes.

- TP06 & TP06 BONUS: Ports & Adapters for microservices MiniSocs Frontend and Anomaly Detection
  Setting up port adapters for minisocs frontend notifying system, anomaly detection, and requesting. Setting up port adapters for anomaly detection administrator alerting system, incidents storage and anomaly detection. Set up of startup modules for both parts of the project. This required setting up some extra interfaces which can be found in common/, and also rearranging the tests to go with the specific adapter they were intended to test.

- TP07: Client libraries and system tests
  Setting up a client library for the MiniSocs frontend microservice REST and SSE server.
  Adding integration and system tests for testing the library.
