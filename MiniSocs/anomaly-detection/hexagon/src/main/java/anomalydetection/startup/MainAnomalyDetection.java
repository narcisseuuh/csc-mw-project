package anomalydetection.startup;

import java.io.IOException;
import java.util.concurrent.TimeoutException;

import org.apache.logging.log4j.Level;
import org.awaitility.Awaitility;

import anomalydetection.AMQPAdapterConsumer;
import anomalydetection.AMQPAdapterProducer;
import anomalydetection.DBServer;
import anomalydetection.api.constants.AMQPNames;
import anomalydetection.api.constants.ORMEclipseLink;
import anomalydetection.common.Log;

/**
 * This class contains the static main method to start up the anomaly detection
 * microservice.
 */
public final class MainAnomalyDetection {

	private AMQPAdapterConsumer consumer = null;
	private AMQPAdapterProducer producer = null;
	private DBServer derbyServer = null;

	private MainAnomalyDetection(
		final String consumerName, final String host
	) throws IOException, TimeoutException {
		derbyServer = new DBServer(host, ORMEclipseLink.NETWORKSERVER_PORT);
		derbyServer.trace(true);
		derbyServer.start();
		Awaitility.await().until(() -> {
		  try { 
		    derbyServer.ping();
		  } catch (Exception ex) {
		    return false;
		  }
		  return true;
		});
		producer = new AMQPAdapterProducer(host);
		consumer = new AMQPAdapterConsumer(derbyServer, consumerName, host, producer);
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
		var brokerURI = args[0];
		Log.setLevel(Log.AMQP, Level.INFO);
		Log.setLevel(Log.ANOMALY, Level.INFO);
		MainAnomalyDetection anomalyDetection = null;
		try {
			anomalyDetection =
				new MainAnomalyDetection(
					AMQPNames.ANOMALY_DETECTION.toString(), brokerURI
				);
			anomalyDetection.consumer.consume();
		} catch (Exception e) {
			System.out.println("failed: " + e.getLocalizedMessage());
		}
		Thread.currentThread().join();
	}
}
