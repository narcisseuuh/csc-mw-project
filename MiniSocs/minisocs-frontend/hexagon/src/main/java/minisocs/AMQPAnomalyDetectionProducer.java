package minisocs;

import java.io.IOException;
import java.net.ConnectException;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

import com.rabbitmq.client.BuiltinExchangeType;
import com.rabbitmq.client.Channel;
import com.rabbitmq.client.Connection;
import com.rabbitmq.client.ConnectionFactory;

import minisocs.api.constants.AMQPNames;

public class AMQPAnomalyDetectionProducer {
	/**
	 * the name of the exchange.
	 */
	public static final String EXCHANGE_NAME =
		AMQPNames.AMQP_EXCHANGE_NAME.toString();
	/**
	 * the number of connection retries.
	 */
	public static final int MAX_RETRIES = 30;
	/**
	 * the waiting time between to connection tentatives.
	 */
	public static final long WAIT_BEFORE_RETRYING = 2;
	/**
	 * the connection to the RabbitMQ broker.
	 */
	private Connection connection;
	/**
	 * the channel for producing.
	 */
	private Channel channel;
	/**
	 * the routing key for producing.
	 */
	private String routingKey;

	/**
	 * constructs a producer that produces log messages with the given routing key.
	 * 
	 * @param routingKey the routing key.
	 * @param message    the log message.
	 * @param host       the host name.
	 * @throws IOException      the communication problems.
	 * @throws TimeoutException broker to long to connect to.
	 */
	public AMQPAnomalyDetectionProducer(final String host) throws IOException, TimeoutException {
		ConnectionFactory factory = new ConnectionFactory();
		factory.setHost(host);
		int retries = 0;
		while (connection == null) {
			try {
				connection = factory.newConnection();
			} catch (ConnectException ex) {
				System.err.println("Something went wrong trying to connect to the broker. Trying again after "
						+ WAIT_BEFORE_RETRYING + " seconds.");
				try {
					TimeUnit.SECONDS.sleep(WAIT_BEFORE_RETRYING);
				} catch (InterruptedException e) {
					Thread.currentThread().interrupt();
				}
				if (retries == MAX_RETRIES) {
					System.err.println("No connection to the broker after " + MAX_RETRIES + " retries. Give up.");
					System.exit(1);
				}
				retries++;
			}
		}
		channel = connection.createChannel();
		channel.exchangeDeclare(EXCHANGE_NAME, BuiltinExchangeType.TOPIC);
		this.routingKey = String.join(".",
			AMQPNames.MINISOCS_FRONTEND.toString(),
			AMQPNames.ANOMALY_DETECTION.toString()
		);
	}

	/**
	 * publishes a message.
	 * 
	 * @throws IOException communication problem with the broker.
	 */
	public void publish(final String message, String key) throws IOException {
		channel.basicPublish(EXCHANGE_NAME, String.join(".", routingKey, key), null, message.getBytes(StandardCharsets.UTF_8));
		System.out.println(" [x] Sent '" + String.join(".", routingKey, key) + "':'" + message + "'");
	}

	/**
	 * closes the channel and the connection with the broker.
	 * 
	 * @throws IOException      communication problem.
	 * @throws TimeoutException broker to long to communicate with.
	 */
	public void close() throws IOException, TimeoutException {
		channel.close();
		connection.close();
	}
}
