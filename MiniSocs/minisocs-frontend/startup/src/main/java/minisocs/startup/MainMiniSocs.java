package minisocs.startup;

import java.io.IOException;
import java.net.URI;
import java.util.concurrent.TimeoutException;

import org.glassfish.grizzly.http.server.HttpServer;
import org.glassfish.jersey.grizzly2.httpserver.GrizzlyHttpServerFactory;
import org.glassfish.jersey.server.ResourceConfig;

import minisocs.AMQPForDetectingAdapter;
import minisocs.MiniSocs;
import minisocs.sse.SseAdapter;
import minisocs.rest.AbstractResource;
import minisocs.rest.AnomalyDetectionResource;
import minisocs.rest.ParticipationResource;
import minisocs.rest.ReadyResource;
import minisocs.rest.SocialNetworkResource;
import minisocs.rest.UserResource;

/**
 * start up the MiniSocs Frontend microservice.
 */
public final class MainMiniSocs {
    private MainMiniSocs() {
    }

    public static void main(final String[] args) throws IOException, TimeoutException {
        if (args.length < 3) {
            throw new IllegalArgumentException(
                    "usage: MainMiniSocs <rabbitmq-host> <rest-base-uri> <sse-base-uri>");
        }

        String rabbitMqHost = args[0];
        URI restBaseUri = URI.create(args[1]);
        URI sseBaseUri = URI.create(args[2]);

        try (var anomalyDetection = new AMQPForDetectingAdapter(rabbitMqHost)) {
            var sseAdapter = new SseAdapter(sseBaseUri);
            var miniSocs = new MiniSocs(sseAdapter, anomalyDetection);
            AbstractResource.setApplicationFacade(miniSocs);

            ResourceConfig resources = new ResourceConfig().registerClasses(
                AnomalyDetectionResource.class,
                ParticipationResource.class,
                ReadyResource.class,
                SocialNetworkResource.class,
                UserResource.class
            );
            HttpServer restServer = GrizzlyHttpServerFactory.createHttpServer(restBaseUri, resources);
            try {
                sseAdapter.start();
                restServer.start();
                try {
                    Thread.currentThread().join();
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                }
            } finally {
                restServer.shutdownNow();
                sseAdapter.shutdown();
            }
        }
    }
}
