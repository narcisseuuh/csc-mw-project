package minisocs;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Instant;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.TimeUnit;
import java.util.Arrays;

import org.awaitility.Awaitility;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import jakarta.ws.rs.core.Response;
import minisocs.api.constants.NewMessageNotificationStrategy;
import minisocs.api.port.driven.fornotifying.Notification;
import minisocs.api.port.driven.fornotifying.RequestForModeration;
import minisocs.api.port.driven.fornotifying.TypeNotification;
import minisocs.api.port.driving.forrequestingminisocs.returnvalues.NewMessages;
import minisocs.api.port.driving.forrequestingminisocs.returnvalues.UserReturnValue;
import minisocs.common.UtilSerialiser;

class MiniSocsClientIT {
    private final String network = "clientNetwork";
    private MiniSocsClient client;

    @BeforeEach
    void setUp() {
	    Awaitility.setDefaultPollDelay(100, TimeUnit.MILLISECONDS);
		Awaitility.setDefaultPollInterval(200, TimeUnit.MILLISECONDS);
		Awaitility.setDefaultTimeout(5, TimeUnit.SECONDS);
	    client = new MiniSocsClient();
	    Awaitility.await().until(() ->
            client.isReady() == Response.Status.OK.getStatusCode()
        );
    }

    @AfterEach
    void tearDown() {
	    if (client != null) {
	        client.close();
	    }
    }

    private UserReturnValue user(String role, NewMessageNotificationStrategy strategy) {
        String pseudo = role + "User";
	    return new UserReturnValue(pseudo, pseudo, pseudo, pseudo + "@example.com", strategy);
    }

    private void addUser(UserReturnValue user) throws Exception {
	    assertOk(client.addUser(
	    	    user.pseudo(), user.name(), user.firstName(),
                user.email(), user.strategy()
            ));
    }

    @Test
    void exercisesRestAndSseClientAgainstFrontend() throws Exception {
        UserReturnValue moderator = user("moderator", NewMessageNotificationStrategy.IMMEDIATE);
        UserReturnValue member = user("member", NewMessageNotificationStrategy.NO_NOTIFICATION);
        addUser(moderator);
        addUser(member);

        assertOk(client.createSseNetwork(network));
        assertOk(client.createSocialNetwork(moderator.pseudo(), network));
        assertOk(client.addMember(member.pseudo(), moderator.pseudo(), network));
        assertTrue(
            client.listUsers().users().stream().anyMatch(
                value -> value.pseudo().equals(member.pseudo())
            )
        );
        assertTrue(
            client.listSocialNetworks().socialNetworks().stream().anyMatch(
                value -> value.name().equals(network)
            )
        );
        assertTrue(
            client.listMembers(network).users().stream().anyMatch(
                value -> value.pseudo().equals(member.pseudo())
            )
        );
        assertTrue(
            client.listModerators(network).users().stream().anyMatch(
                value -> value.pseudo().equals(moderator.pseudo())
            )
        );

        Instant timestamp = Instant.now();
        String moderatedContent = "client message";
        CopyOnWriteArrayList<Notification> moderationRequests = new CopyOnWriteArrayList<>();
        try (var consumer = client.subscribeToModerationRequests(network, moderationRequests::add)) {
            assertOk(client.postMessage(member.pseudo(), moderatedContent, network, timestamp));
            Awaitility.await().until(() -> moderationRequests.size() == 1);
        }
        assertEquals(TypeNotification.MODERATION_REQUEST, moderationRequests.get(0).type());
        RequestForModeration request = UtilSerialiser.readValue(
            moderationRequests.get(0).content(), RequestForModeration.class
        );
        assertEquals(network, request.nameSocialNetwork());
        assertEquals(timestamp, request.instant());

        assertOk(client.moderateMessage(moderator.pseudo(), network, timestamp, true));
        NewMessages messages = client.readLatestMessages(member.pseudo(), network);
        assertTrue(
            Arrays.stream(messages.newMessages()).anyMatch(
                message -> message.content().equals(moderatedContent)
            )
        );

        CopyOnWriteArrayList<Notification> newMessages = new CopyOnWriteArrayList<>();
        String immediateContent = "SSE message";
        try (var consumer = client.subscribeToNewMessages(
        	network, NewMessageNotificationStrategy.IMMEDIATE, newMessages::add)) {
            assertOk(client.postMessage(moderator.pseudo(), immediateContent, network, Instant.now()));
            Awaitility.await().until(() -> newMessages.size() == 1);
        }
        assertEquals(TypeNotification.NEW_MESSAGE, newMessages.get(0).type());
        NewMessages notification = UtilSerialiser.readValue(
            newMessages.get(0).content(), NewMessages.class
        );
        assertEquals(immediateContent, notification.newMessages()[0].content());

        assertOk(client.closeSocialNetwork(network, moderator.pseudo()));
        assertOk(client.deactivateUser(member.pseudo()));
        assertOk(client.deactivateUser(moderator.pseudo()));
    }

    private void assertOk(int status) {
        assertEquals(
            Response.Status.OK.getStatusCode(),
            status
        );
    }
}
