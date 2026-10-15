package anomalydetection;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.IOException;
import java.time.Instant;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

import org.awaitility.Awaitility;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import anomalydetection.api.constants.AnomalyType;
import anomalydetection.api.constants.AMQPNames;
import anomalydetection.api.constants.ORMEclipseLink;
import anomalydetection.api.exceptions.UnfeasibleOperation;
import anomalydetection.api.port.driving.fordetecting.api.DetectionTarget;
import anomalydetection.api.port.driving.fordetecting.events.AddAnomalyDetectionEvent;
import anomalydetection.api.port.driving.fordetecting.events.AddNewMessageAndDetectAnomalyEvent;
import anomalydetection.api.port.driving.fordetecting.events.Message;
import anomalydetection.common.UtilSerialiser;

class AnomalyDetectionIT {

    private final String HOST = "localhost";
    private final String ADMINISTRATOR = "administrator";

    private AMQPAdapterConsumer consumer;
    private AMQPAdapterProducer producer;
    private DBServer derbyServer;

    @BeforeEach
    void setUp() throws IOException, TimeoutException, UnfeasibleOperation {
		Awaitility.setDefaultPollDelay(100, TimeUnit.MILLISECONDS);
		Awaitility.setDefaultPollInterval(200, TimeUnit.MILLISECONDS);
		Awaitility.setDefaultTimeout(5, TimeUnit.SECONDS);
        producer =
            new AMQPAdapterProducer(
                HOST,
                AMQPNames.MINISOCS_FRONTEND.toString(),
                AMQPNames.ANOMALY_DETECTION.toString()
            );
        derbyServer = new DBServer(HOST, ORMEclipseLink.NETWORKSERVER_PORT);
        Awaitility.await().until(() -> {
		  try { 
		    derbyServer.ping();
		  } catch (Exception ex) {
		    return false;
		  }
		  return true;
		});
        consumer =
            new AMQPAdapterConsumer(
                derbyServer,
                ADMINISTRATOR,
                HOST,
                producer
            );
        if (consumer == null) {
            throw new UnfeasibleOperation("failed to create consumer.");
        }
        consumer.consume();
    }

    @AfterEach
    void tearDown() throws Exception {
        consumer.close();
        producer.close();
    }

    @Test
    void shouldConsumeAnomalyDetectionEventsFromTheFrontend() throws Exception {
        DetectionTarget target =
            new DetectionTarget("socialNetwork", "pseudo");
        AddAnomalyDetectionEvent addDetectionType =
            new AddAnomalyDetectionEvent(target, AnomalyType.INAPPROPRIATE_VOCABULARY);

        Message message =
            new Message(
                "socialNetwork",
                "pseudo",
                Instant.now(),
                "this message contains inappropriate language"
            );
        AddNewMessageAndDetectAnomalyEvent addMessage =
            new AddNewMessageAndDetectAnomalyEvent(message);

        producer.publish(
            UtilSerialiser.writeValueAsString(addDetectionType),
            AddAnomalyDetectionEvent.class.getSimpleName()
        );
        producer.publish(
            UtilSerialiser.writeValueAsString(addMessage),
            AddNewMessageAndDetectAnomalyEvent.class.getSimpleName()
        );

        Awaitility.await().until(() -> consumer.getNbMsgReceived() >= 2);
        assertEquals(2, consumer.getNbMsgReceived());
    }
}
