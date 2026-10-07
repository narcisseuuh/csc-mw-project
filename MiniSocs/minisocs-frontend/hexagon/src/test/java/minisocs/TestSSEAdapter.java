package minisocs;

import java.io.IOException;
import java.net.URI;
import java.time.Instant;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.TimeUnit;

import org.awaitility.Awaitility;
import org.glassfish.grizzly.http.server.HttpServer;
import org.glassfish.jersey.grizzly2.httpserver.GrizzlyHttpServerFactory;
import org.glassfish.jersey.server.ResourceConfig;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import jakarta.ws.rs.client.Client;
import jakarta.ws.rs.client.ClientBuilder;
import jakarta.ws.rs.client.Entity;
import jakarta.ws.rs.client.WebTarget;
import jakarta.ws.rs.core.Response;
import minisocs.api.constants.NewMessageNotificationStrategy;
import minisocs.api.port.driven.fornotifying.Notification;
import minisocs.api.port.driven.fornotifying.RequestForModeration;
import minisocs.api.port.driven.fornotifying.TypeNotification;
import minisocs.api.port.driving.forrequestingminisocs.commands.AddUserCommand;
import minisocs.api.port.driving.forrequestingminisocs.commands.CreateSocialNetworkCommand;
import minisocs.api.port.driving.forrequestingminisocs.commands.PostMessageCommand;
import minisocs.api.port.driving.forrequestingminisocs.returnvalues.NewMessages;
import minisocs.common.UtilSerialiser;
import minisocs.rest.AbstractResource;
import minisocs.rest.ParticipationResource;
import minisocs.rest.ReadyResource;
import minisocs.rest.SocialNetworkResource;
import minisocs.rest.UserResource;
import minisocs.sse.SseAdapter;
import minisocs.sse.SseNotificationConsumer;

class TestSSEAdapter {
    private static final String REST_BASE_URI = "http://localhost:8085/MyServer";
    private static final String SSE_BASE_URI = "http://localhost:8084/MySseServer";
    private static final String SOCIAL_NETWORK = "sseNetwork";

    private HttpServer restServer;
    private SseAdapter sseAdapter;
    private Client client;
    private WebTarget restService;
    private WebTarget sseService;
    private MiniSocsAPI miniSocs;

    @BeforeEach
    void setUp() throws IOException {
		Awaitility.setDefaultPollDelay(100, TimeUnit.MILLISECONDS);
		Awaitility.setDefaultPollInterval(200, TimeUnit.MILLISECONDS);
		Awaitility.setDefaultTimeout(5, TimeUnit.SECONDS);

        sseAdapter = new SseAdapter();
        sseAdapter.start();

        miniSocs = new MiniSocs(sseAdapter);
        AbstractResource.setApplicationFacade(miniSocs);
        var restResources = new ResourceConfig().packages(
                UserResource.class.getPackageName(),
                SocialNetworkResource.class.getPackageName(),
                ReadyResource.class.getPackageName(),
                ParticipationResource.class.getPackageName());
        restServer = GrizzlyHttpServerFactory.createHttpServer(URI.create(REST_BASE_URI), restResources);
        restServer.start();

        client = ClientBuilder.newClient();
        restService = client.target(REST_BASE_URI);
        sseService = client.target(SSE_BASE_URI);
        Awaitility.await().until(restServer::isStarted);
        Awaitility.await().until(sseAdapter::isStarted);
    }

    @AfterEach
    void tearDown() {
        if (client != null) {
            client.close();
        }
        if (restServer != null) {
            restServer.shutdownNow();
        }
        if (sseAdapter != null) {
            sseAdapter.shutdown();
        }
    }

    private void createSseNetwork() {
        Response response = sseService.path("notification/create").queryParam("snname", SOCIAL_NETWORK)
                .request().post(Entity.text(""));
        Assertions.assertEquals(Response.Status.OK.getStatusCode(), response.getStatus());
        response.close();
    }

    private void addUser(String pseudo, NewMessageNotificationStrategy strategy) throws Exception {
        AddUserCommand command =
            new AddUserCommand(pseudo, pseudo, pseudo, pseudo + "@example.com", strategy);
        Response response = restService.path("user/add").request()
                .post(Entity.text(UtilSerialiser.writeValueAsString(command)));
        Assertions.assertEquals(Response.Status.OK.getStatusCode(), response.getStatus());
        response.close();
    }

    private void createSocialNetwork(String creator) throws Exception {
        CreateSocialNetworkCommand command =
            new CreateSocialNetworkCommand(creator, SOCIAL_NETWORK);
        Response response = restService.path("socialnetwork/create").request()
                .post(Entity.text(UtilSerialiser.writeValueAsString(command)));
        Assertions.assertEquals(Response.Status.OK.getStatusCode(), response.getStatus());
        response.close();
    }

    private void addMember(String member, String moderator) {
        Response response = restService.path("socialnetwork/" + SOCIAL_NETWORK + "/add_member")
                .queryParam("moderator", moderator).request().put(Entity.text(member));
        Assertions.assertEquals(Response.Status.OK.getStatusCode(), response.getStatus());
        response.close();
    }

    private void postMessage(String author, String content) throws Exception {
        PostMessageCommand command =
            new PostMessageCommand(author, SOCIAL_NETWORK, content, Instant.now());
        Response response = restService.path("participation/post").request()
                .put(Entity.text(UtilSerialiser.writeValueAsString(command)));
        Assertions.assertEquals(Response.Status.OK.getStatusCode(), response.getStatus());
        response.close();
    }

    @Test
    void receivesNewMessageThroughSse() throws Exception {
        CopyOnWriteArrayList<Notification> received =
            new CopyOnWriteArrayList<>();
        createSseNetwork();
        addUser("moderator", NewMessageNotificationStrategy.IMMEDIATE);
        createSocialNetwork("moderator");

        try (var consumer = new SseNotificationConsumer(
                sseService, SOCIAL_NETWORK, NewMessageNotificationStrategy.IMMEDIATE,
                received::add, Assertions::fail, () -> { })) {
            postMessage("moderator", "hello through SSE");
            Awaitility.await().until(() -> received.size() == 1);
        }

        Assertions.assertEquals(TypeNotification.NEW_MESSAGE, received.get(0).type());
        NewMessages messages = UtilSerialiser.readValue(received.get(0).content(), NewMessages.class);
        Assertions.assertEquals("hello through SSE", messages.newMessages()[0].content());
    }

    @Test
    void receivesModerationRequestThroughSse() throws Exception {
        CopyOnWriteArrayList<Notification> received =
            new CopyOnWriteArrayList<>();
        createSseNetwork();
        addUser("moderator", NewMessageNotificationStrategy.IMMEDIATE);
        addUser("member", NewMessageNotificationStrategy.NO_NOTIFICATION);
        createSocialNetwork("moderator");
        addMember("member", "moderator");

        try (var consumer = SseNotificationConsumer.forModerator(
                sseService, SOCIAL_NETWORK, received::add, Assertions::fail, () -> { })) {
            postMessage("member", "needs moderation");
            Awaitility.await().until(() -> received.size() == 1);
        }

        Assertions.assertEquals(TypeNotification.MODERATION_REQUEST, received.get(0).type());
        RequestForModeration request =
            UtilSerialiser.readValue(received.get(0).content(), RequestForModeration.class);
        Assertions.assertEquals(SOCIAL_NETWORK, request.nameSocialNetwork());
    }
}