package minisocs;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Instant;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.TimeUnit;

import org.awaitility.Awaitility;
import org.junit.jupiter.api.Test;

import jakarta.ws.rs.core.Response;
import minisocs.api.constants.NewMessageNotificationStrategy;
import minisocs.api.port.driven.fornotifying.Notification;
import minisocs.api.port.driven.fornotifying.TypeNotification;
import minisocs.api.port.driving.forrequestingminisocs.returnvalues.NewMessages;
import minisocs.common.UtilSerialiser;

class MiniSocsSystemIT {
    @Test
    void clientExercisesTheRunningMiniSocsSystem() throws Exception {
        Awaitility.setDefaultPollDelay(100, TimeUnit.MILLISECONDS);
		Awaitility.setDefaultPollInterval(200, TimeUnit.MILLISECONDS);
		Awaitility.setDefaultTimeout(5, TimeUnit.SECONDS);

        String network = "systemNetwork";
        String moderator = "systemmoderator";
        String member = "systemmember";
        String content = "system message";

        try (MiniSocsClient client = new MiniSocsClient()) {
            Awaitility.await().until(() -> client.isReady() == Response.Status.OK.getStatusCode());
            assertOk(client.createSseNetwork(network));
            assertOk(
                client.addUser(
                    moderator, moderator, moderator, moderator + "@example.com",
                    NewMessageNotificationStrategy.IMMEDIATE
                )
            );
            assertOk(
                client.addUser(
                    member, member, member, member + "@example.com",
                    NewMessageNotificationStrategy.NO_NOTIFICATION
                )
            );
            assertOk(client.createSocialNetwork(moderator, network));
            assertOk(client.addMember(member, moderator, network));

            CopyOnWriteArrayList<Notification> received = new CopyOnWriteArrayList<>();
            try (var consumer = client.subscribeToNewMessages(
                    network, NewMessageNotificationStrategy.IMMEDIATE, received::add)) {
                assertOk(client.postMessage(moderator, content, network, Instant.now()));
                Awaitility.await().until(() -> received.size() == 1);
            }

            assertEquals(TypeNotification.NEW_MESSAGE, received.get(0).type());
            NewMessages notifications =
                    UtilSerialiser.readValue(received.get(0).content(), NewMessages.class);
            assertEquals(content, notifications.newMessages()[0].content());
            assertTrue(client.readLatestMessages(member, network).newMessages().length > 0);
        }
    }

    private void assertOk(int status) {
        assertEquals(Response.Status.OK.getStatusCode(), status);
    }
}