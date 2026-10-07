package anomalydetection;

import java.io.IOException;
import java.net.ConnectException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicInteger;

import com.rabbitmq.client.Consumer;
import com.rabbitmq.client.DefaultConsumer;
import com.rabbitmq.client.Envelope;

import anomalydetection.api.exceptions.UnfeasibleOperation;
import anomalydetection.api.constants.AMQPNames;
import anomalydetection.api.port.driving.fordetecting.events.Event;
import anomalydetection.api.port.driving.fordetecting.api.AnomalyDetectionAPI;
import anomalydetection.api.port.driving.fordetecting.events.AddAnomalyDetectionEvent;
import anomalydetection.api.port.driving.fordetecting.events.AddNewMessageAndDetectAnomalyEvent;
import anomalydetection.common.UtilSerialiser;

import com.rabbitmq.client.AMQP;
import com.rabbitmq.client.Channel;
import com.rabbitmq.client.Connection;
import com.rabbitmq.client.BuiltinExchangeType;
import com.rabbitmq.client.ConnectionFactory;

public class AMQPAdapterConsumer {

    /**
	 * the connection to the RabbitMQ broker.
	 */
	private Connection connection;
	/**
	 * the channel for consuming.
	 */
	private Channel channel;
	/**
	 * the consumer thread.
	 */
	private Consumer consumer;
	/**
	 * the binding keys.
	 */
	private List<String> bindingKeys = List.of(
		AddAnomalyDetectionEvent.class.getSimpleName(),
		AddNewMessageAndDetectAnomalyEvent.class.getSimpleName()
	);
    /**
     * the consume adapter façade.
     */
    private AnomalyDetectionAPI anomalyDetector;
	/**
	 * the name of the queue.
	 */
	private String queueName;
	/**
	 * the number of messages that have been received by this consumer.
	 */
	private int nbMsgReceived = 0;
	/**
	 * the total number of messages that have been received by all the consumers.
	 * This attribute is shared by all the consumers when executed in JUnit tests.
	 * Then, this is an atomic integer.
	 */
	private static AtomicInteger totalNbMsgReceived = new AtomicInteger(0);
    
    /**
	 * constructs a consumer that will receive log messages from several binding
	 * keys.
	 * <p>
	 * The method
	 * {@link DefaultConsumer#handleDelivery(String, Envelope, com.rabbitmq.client.AMQP.BasicProperties, byte[])}
	 * is called when consuming.
	 * 
	 * @param args the name of the consumer.
	 * @param host the host name.
	 * @param keys a collection of binding keys.
	 * @throws IOException      the communication problems.
	 * @throws TimeoutException broker to long to connect to.
	 */
	public AMQPAdapterConsumer(
		DBServer derbyServer, String consumerName, String host, AMQPAdapterProducer producer
	) throws IOException, TimeoutException {
		var incidentsStorer = new ForStoringIncidents(derbyServer);
		anomalyDetector = new AnomalyDetection(producer, incidentsStorer);
		ConnectionFactory factory = new ConnectionFactory();
		factory.setHost(host);
		int retries = 0;
		while (connection == null) {
			try {
				connection = factory.newConnection();
			} catch (ConnectException ex) {
                System.err.println("Something went wrong trying to connect to the broker. Trying again after "
						+ AMQPAdapterProducer.WAIT_BEFORE_RETRYING + " seconds.");
				try {
					TimeUnit.SECONDS.sleep(AMQPAdapterProducer.WAIT_BEFORE_RETRYING);
				} catch (InterruptedException e) {
					Thread.currentThread().interrupt();
				}
				if (retries == AMQPAdapterProducer.MAX_RETRIES) {
					System.err.println(
							"No connection to the broker after " + AMQPAdapterProducer.MAX_RETRIES + " retries. Give up.");
					System.exit(1);
				}
				retries++;
			}
		}
		channel = connection.createChannel();
		channel.exchangeDeclare(AMQPAdapterProducer.EXCHANGE_NAME, BuiltinExchangeType.TOPIC);
		queueName = channel.queueDeclare().getQueue();
		for (String bindingKey : bindingKeys) {
			String key = genRoutingKey(AMQPNames.ANOMALY_DETECTION.toString(), consumerName, bindingKey);
			System.out.println(" [x] Consumer " + consumerName + " binds queue " + queueName + " to exchange "
					+ AMQPAdapterProducer.EXCHANGE_NAME + " with routing key " + key);
			channel.queueBind(queueName, AMQPAdapterProducer.EXCHANGE_NAME, key);
		}
		System.out.println(" [x] Consumer " + consumerName + " is waiting for messages. To exit press CTRL+C");
		consumer = new DefaultConsumer(channel) {
			@Override
			public void handleDelivery(
                final String consumerTag, final Envelope envelope,
			    final AMQP.BasicProperties properties, final byte[] body
            ) throws IOException {
                String message = new String(body, StandardCharsets.UTF_8);
				String routingKey = envelope.getRoutingKey();
				nbMsgReceived++;
				totalNbMsgReceived.incrementAndGet();
				System.out.println(" [x] Consumer received enveloppe with routing Key : " + routingKey);
				try {
					if (routingKey.equals(genRoutingKey(AMQPNames.ANOMALY_DETECTION.toString(), consumerName,
						AddAnomalyDetectionEvent.class))) {
						anomalyDetector.addAnAnomalyDetectionType(
							UtilSerialiser.readValue(message, AddAnomalyDetectionEvent.class)
						);
					} else if (routingKey.equals(genRoutingKey(AMQPNames.ANOMALY_DETECTION.toString(), consumerName,
						AddNewMessageAndDetectAnomalyEvent.class))) {
						anomalyDetector.addNewMessageAndPerformAnomalyDetection(
							UtilSerialiser.readValue(message, AddNewMessageAndDetectAnomalyEvent.class)
						);
					}
				} catch (UnfeasibleOperation e) {
					System.err.println(" [!] Consumer: failed to run façade '" + e.getLocalizedMessage() + "'");
				}
			}
		};
	}

	private<T extends Event> String genRoutingKey(String producerName, String consumerName, Class<T> event) {
		return String.join(".", producerName, consumerName, event.getSimpleName());
	}

	private String genRoutingKey(String producerName, String consumerName, String bindingKey) {
		return String.join(".", producerName, consumerName, bindingKey);
	}

	/**
	 * starts consuming and consumes—i.e. calls
	 * {@link DefaultConsumer#handleDelivery(String, Envelope, com.rabbitmq.client.AMQP.BasicProperties, byte[])}.
	 * 
	 * @return the AMQP response.
	 * @throws IOException communication problem with the broker.
	 */
	public String consume() throws IOException {
		return channel.basicConsume(queueName, true, consumer);
	}

	/**
	 * closes the channel and the connection with the broker.
	 * 
	 * @throws IOException      communication problem.
	 * @throws TimeoutException broker to long to communicate with.
	 */
	public void close() throws IOException, TimeoutException {
		if (channel != null) {
			channel.close();
		}
		if (connection != null) {
			connection.close();
		}
	}

	/**
	 * gets the number of messages received by this consumer.
	 * 
	 * @return the number of messages.
	 */
	public int getNbMsgReceived() {
		return nbMsgReceived;
	}

	/**
	 * gets the number of messages received by all the consumers. The method is not
	 * synchronised since the integer is atomic.
	 * 
	 * @return the total number of messages.
	 */
	public static int getNTotalbMsgReceived() {
		return totalNbMsgReceived.get();
	}
}
