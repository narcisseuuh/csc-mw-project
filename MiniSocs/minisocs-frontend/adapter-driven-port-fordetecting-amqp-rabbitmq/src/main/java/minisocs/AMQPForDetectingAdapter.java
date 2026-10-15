package minisocs;

import java.io.IOException;
import java.util.Objects;
import java.util.concurrent.TimeoutException;

import anomalydetection.api.port.driving.fordetecting.events.AddAnomalyDetectionEvent;
import anomalydetection.api.port.driving.fordetecting.events.AddNewMessageAndDetectAnomalyEvent;
import anomalydetection.api.port.driving.fordetecting.events.Message;
import minisocs.api.exceptions.UnfeasibleOperation;
import minisocs.api.port.driven.fordetecting.api.ForDetecting;
import minisocs.api.port.driven.fordetecting.api.command.AddNewMessageAndDetectAnomalyCommand;
import minisocs.api.port.driven.fordetecting.api.command.MessageForDetection;
import minisocs.api.port.driving.forrequestingminisocs.commands.AddAnomalyDetectionCommand;
import minisocs.common.UtilSerialiser;
import anomalydetection.api.port.driving.fordetecting.api.DetectionTarget;

/**
 * AMQP adapter for the frontend's anomaly-detection driven port.
 */
public final class AMQPForDetectingAdapter implements ForDetecting, AutoCloseable {
    private final AMQPAnomalyDetectionProducer producer;

    public AMQPForDetectingAdapter(final String host) throws IOException, TimeoutException {
        producer = new AMQPAnomalyDetectionProducer(host);
    }

    @Override
    public void addAnAnomalyDetectionType(final AddAnomalyDetectionCommand command)
            throws UnfeasibleOperation {
        if (command == null) {
            throw new UnfeasibleOperation("command cannot be null");
        }
        DetectionTarget target =
            new DetectionTarget(
                command.target().snName(),
                command.target().pseudo()
            );
        AnomalyType type = AnomalyType.valueOf(command.anomalyType().name());
        AddAnomalyDetectionEvent anomalyDetectionEvent =
            new AddAnomalyDetectionEvent(
                target, type
            );
        publish(anomalyDetectionEvent);
    }

    @Override
    public void addNewMessageAndPerformAnomalyDetection(
            final AddNewMessageAndDetectAnomalyCommand command) throws UnfeasibleOperation {
        if (command == null) {
            throw new UnfeasibleOperation("command cannot be null");
        }
        MessageForDetection messageDetection = command.message();
        Message msg = new Message(
            messageDetection.nameSocialNetwork(),
            messageDetection.userPseudo(),
            messageDetection.instant(),
            messageDetection.content()
        );
        AddNewMessageAndDetectAnomalyEvent addNewMessageEvent =
            new AddNewMessageAndDetectAnomalyCommand(msg);
        publish(addNewMessageEvent);
    }

    private void publish(final Object event) throws UnfeasibleOperation {
        try {
            producer.publish(
                UtilSerialiser.writeValueAsString(event),
                event.getClass().getSimpleName()
            );
        } catch (IOException ex) {
            throw new UnfeasibleOperation("failed to publish anomaly-detection event: " + ex.getMessage());
        }
    }

    @Override
    public void close() throws IOException {
        producer.close();
    }
}
