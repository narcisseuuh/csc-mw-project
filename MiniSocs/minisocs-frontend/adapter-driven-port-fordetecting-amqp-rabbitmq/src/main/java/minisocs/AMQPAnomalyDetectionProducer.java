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

final class AMQPAnomalyDetectionProducer implements AutoCloseable {
    private static final String EXCHANGE_NAME = AMQPNames.AMQP_EXCHANGE_NAME.toString();
    private static final int MAX_RETRIES = 30;
    private static final long WAIT_BEFORE_RETRYING = 2;

    private final Connection connection;
    private final Channel channel;
    private final String routingKey;

    AMQPAnomalyDetectionProducer(final String host) throws IOException, TimeoutException {
        ConnectionFactory factory = new ConnectionFactory();
        factory.setHost(host);
        Connection establishedConnection = null;
        int retries = 0;
        while (establishedConnection == null) {
            try {
                establishedConnection = factory.newConnection();
            } catch (ConnectException ex) {
                if (retries == MAX_RETRIES) {
                    throw new IOException("No connection to the broker after " + MAX_RETRIES + " retries", ex);
                }
                try {
                    TimeUnit.SECONDS.sleep(WAIT_BEFORE_RETRYING);
                } catch (InterruptedException interrupted) {
                    Thread.currentThread().interrupt();
                    throw new IOException("Interrupted while connecting to the broker", interrupted);
                }
                retries++;
            }
        }
        connection = establishedConnection;
        channel = connection.createChannel();
        channel.exchangeDeclare(EXCHANGE_NAME, BuiltinExchangeType.TOPIC);
        routingKey = String.join(
            ".",
            AMQPNames.MINISOCS_FRONTEND.toString(),
            AMQPNames.ANOMALY_DETECTION.toString()
        );
    }

    void publish(final String message, final String eventName) throws IOException {
        String key = String.join(".", routingKey, eventName);
        channel.basicPublish(EXCHANGE_NAME, key, null, message.getBytes(StandardCharsets.UTF_8));
    }

    @Override
    public void close() throws IOException {
        try {
            channel.close();
            connection.close();
        } catch (TimeoutException ex) {
            throw new IOException("Timed out while closing the AMQP connection", ex);
        }
    }
}
