package anomalydetection.startup;

import java.io.IOException;
import java.time.Instant;
import java.util.concurrent.TimeoutException;

import org.apache.logging.log4j.Level;

import anomalydetection.AMQPAdapterConsumer;
import anomalydetection.AMQPAdapterProducer;
import anomalydetection.api.port.driving.fordetecting.events.AddNewMessageAndDetectAnomalyEvent;
import anomalydetection.api.port.driving.fordetecting.events.Message;
import anomalydetection.common.Log;
import anomalydetection.common.UtilSerialiser;

/**
 * This class contains the static main method to start up the anomaly detection
 * microservice.
 */
public final class MainAnomalyDetection {

	private AMQPAdapterConsumer consumer = null;
	private AMQPAdapterProducer producer = null;

	private MainAnomalyDetection(
		final String consumerName, final String host, final String routingKey
	) throws IOException, TimeoutException {
		producer = new AMQPAdapterProducer(routingKey, host);
		consumer = new AMQPAdapterConsumer(consumerName, host, producer);
	}

	/**
	 * the entry point.
	 * 
	 * @param args the arguments.
	 * @throws InterruptedException     in case of problem.
	 */
	public static void main(final String[] args) throws InterruptedException {
		if (args.length != 1) {
			throw new IllegalArgumentException("missing arguments: broker URI");
		}
		if (args[0] == null || args[0].isEmpty()) {
			throw new IllegalArgumentException("broker URI cannot be null or empty");
		}
		AddNewMessageAndDetectAnomalyEvent anomalyDetectionEvent =
			new AddNewMessageAndDetectAnomalyEvent(
				new Message("socialNetwork", "pseudo", Instant.now(), "content")
			);
		var brokerURI = args[0];
		Log.setLevel(Log.AMQP, Level.INFO);
		Log.setLevel(Log.ANOMALY, Level.INFO);
		try {
			MainAnomalyDetection anomalyDetection =
				new MainAnomalyDetection(
					"administrator", brokerURI, genAdminRoutingKey()
				);
			anomalyDetection.producer.publish(
				UtilSerialiser.writeValueAsString(anomalyDetectionEvent),
				AddNewMessageAndDetectAnomalyEvent.class.getSimpleName()
			);
			anomalyDetection.consumer.consume();
			anomalyDetection.consumer.close();
			anomalyDetection.producer.close();
		} catch (IOException | TimeoutException e) {
			System.out.println("failed: " + e.getLocalizedMessage());
		}
		Thread.currentThread().join();
	}

	private static String genAdminRoutingKey() {
		return String.join(".", AMQPAdapterProducer.EXCHANGE_NAME, "administrator");
	}
}
