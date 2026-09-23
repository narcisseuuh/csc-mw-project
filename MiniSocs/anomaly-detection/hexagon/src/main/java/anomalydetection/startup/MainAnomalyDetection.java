package anomalydetection.startup;

import org.apache.logging.log4j.Level;

import anomalydetection.common.Log;

/**
 * This class contains the static main method to start up the anomaly detection
 * microservice.
 */
public final class MainAnomalyDetection {
	private MainAnomalyDetection() {
		// nop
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
		// TODO
		Thread.currentThread().join();
	}
}
