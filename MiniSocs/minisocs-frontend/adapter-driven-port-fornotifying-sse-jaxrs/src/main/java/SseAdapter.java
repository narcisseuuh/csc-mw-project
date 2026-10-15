package minisocs.sse;

import java.io.IOException;
import java.net.URI;

import org.glassfish.grizzly.http.server.HttpServer;
import org.glassfish.jersey.grizzly2.httpserver.GrizzlyHttpServerFactory;
import org.glassfish.jersey.server.ResourceConfig;

import minisocs.api.constants.NewMessageNotificationStrategy;
import minisocs.api.port.driven.fornotifying.ForRegistering;
import minisocs.api.port.driven.fornotifying.Notification;
import minisocs.api.port.driven.fornotifying.NotificationConsumer;

public class SseAdapter implements ForRegistering {

	static final String DEFAULT_BASE_URI = "http://localhost:8084/MySseServer/";
    static HttpServer server = null;

    /**
	 * starts Grizzly HTTP server exposing JAX-RS resources.
	 */
	public SseAdapter() {
		this(URI.create(DEFAULT_BASE_URI));
	}

	public SseAdapter(final URI baseURI) {
		var rc = new ResourceConfig().packages(
            NotificationResource.class.getPackageName(),
            ReadyResource.class.getPackageName()
        );
		server = GrizzlyHttpServerFactory.createHttpServer(baseURI, rc);
	}

    public void start() throws IOException {
        server.start();
    }

    public void shutdown() {
        server.shutdownNow();
    }

    public boolean isStarted() {
        return server.isStarted();
    }

    public void notify(String snName, Notification notification) {
		NotificationResource resource =
			NotificationResource.getNotificationResource();
		if (resource != null) {
			resource.notify(snName, notification);
		}
    }

    /**
     * The SSE adapter “implements” the ForRegistering interface, but some of the methods of ForRegistering do not make sense:
     * this is so because they were useful for the Java Flow API adapter but the SSE adapter works differently.
     * In the Java Flow API solution, methods createSocialNetwork and addUserConsumerObjectFor* serve for the registration.
     * In the SSE adapter, they correspond to SSE resource endpoints.
     * Therefore, in your SSE adapter, the body of these methods will be empty.
     */
    public void createSocialNetwork(String snName, String user, NewMessageNotificationStrategy strategy) {}
    public void addMemberToSocialNetwork(String snName, String userPseudo, NewMessageNotificationStrategy strategy) {}
	public void addUserConsumerObjectForModerationRequests(String userPseudo, NotificationConsumer consumer) {}
    public void addUserConsumerObjectForNewMessages(String userPseudo, NewMessageNotificationStrategy strategy, NotificationConsumer consumer) {}
}
