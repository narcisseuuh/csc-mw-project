package minisocs;

import java.time.Instant;
import java.util.function.Consumer;

import minisocs.api.beans.SocialNetworkListBean;
import minisocs.api.beans.UserListBean;
import minisocs.api.constants.NewMessageNotificationStrategy;
import minisocs.api.port.driven.fornotifying.Notification;
import minisocs.api.port.driving.forrequestingminisocs.commands.AddUserCommand;
import minisocs.api.port.driving.forrequestingminisocs.commands.CreateSocialNetworkCommand;
import minisocs.api.port.driving.forrequestingminisocs.commands.ModerateMessageCommand;
import minisocs.api.port.driving.forrequestingminisocs.commands.PostMessageCommand;
import minisocs.api.port.driving.forrequestingminisocs.returnvalues.NewMessages;

import jakarta.ws.rs.client.Client;
import jakarta.ws.rs.client.ClientBuilder;
import jakarta.ws.rs.client.Entity;
import jakarta.ws.rs.client.WebTarget;
import jakarta.ws.rs.core.Response;
import minisocs.common.UtilSerialiser;
import minisocs.sse.SseNotificationConsumer;

public class MiniSocsClient implements AutoCloseable {
    private static final String REST_BASE_URI = "http://localhost:8085/MyServer";
    private static final String SSE_BASE_URI = "http://localhost:8084/MySseServer";

    private final Client client;
    private final WebTarget restService;
    private final WebTarget sseService;

    public MiniSocsClient() {
        client = ClientBuilder.newClient();
        restService = client.target(REST_BASE_URI);
        sseService = client.target(SSE_BASE_URI);
    }

    @Override
    public void close() {
        if (client != null) {
            client.close();
        }
    }

    public int createSseNetwork(String socialNetworkName) {
        Response response = sseService.path("notification/create")
                .queryParam("snname", socialNetworkName)
                .request().post(Entity.text(""));
        var status = response.getStatus();
        response.close();
        return status;
    }

    public SseNotificationConsumer subscribeToNewMessages(
            String socialNetworkName, NewMessageNotificationStrategy strategy,
            Consumer<Notification> onEvent, Consumer<Throwable> onError, Runnable onComplete) {
        return new SseNotificationConsumer(
            sseService, socialNetworkName, strategy,
            onEvent, onError, onComplete
        );
    }

    public SseNotificationConsumer subscribeToNewMessages(
            String socialNetworkName, NewMessageNotificationStrategy strategy,
            Consumer<Notification> onEvent
    ) {
        return subscribeToNewMessages(
            socialNetworkName, strategy, 
            onEvent, null, null
        );
    }

    public SseNotificationConsumer subscribeToModerationRequests(
            String socialNetworkName, Consumer<Notification> onEvent,
            Consumer<Throwable> onError, Runnable onComplete
    ) {
        return SseNotificationConsumer.forModerator(
            sseService, socialNetworkName,
            onEvent, onError, onComplete
        );
    }

    public SseNotificationConsumer subscribeToModerationRequests(
            String socialNetworkName, Consumer<Notification> onEvent
    ) {
        return subscribeToModerationRequests(
            socialNetworkName, onEvent,
            null, null
        );
    }

    public int isReady() {
        Response response = restService.path("isready").request().get();
        var status = response.getStatus();
        response.close();
        return status;
    }

    public int addUser(
        String pseudo, String name, String firstName,
        String email, NewMessageNotificationStrategy strategy
    ) throws Exception {
        AddUserCommand command =
            new AddUserCommand(pseudo, name, firstName, email, strategy);
        Response response = restService.path("user/add").request()
                .post(Entity.text(UtilSerialiser.writeValueAsString(command)));
        var status = response.getStatus();
		response.close();
		return status;
    }

    public UserListBean listUsers() throws Exception {
        Response response = restService.path("user/list").request().get();
        UserListBean users = UtilSerialiser.readValue(
            response.readEntity(String.class),
            UserListBean.class
        );
        response.close();
        return users;
    }

    public int deactivateUser(String pseudo) {
        Response response = restService.path("user").path(pseudo).path("deactivate")
                .request().delete();
        var status = response.getStatus();
		response.close();
		return status;
    }

    public int createSocialNetwork(String creator, String socialNetworkName) throws Exception {
        CreateSocialNetworkCommand command =
            new CreateSocialNetworkCommand(creator, socialNetworkName);
        Response response = restService.path("socialnetwork/create").request()
                .post(Entity.text(UtilSerialiser.writeValueAsString(command)));
        var status = response.getStatus();
		response.close();
		return status;
    }

    public SocialNetworkListBean listSocialNetworks() throws Exception {
        Response response = restService.path("socialnetwork/list").request().get();
        SocialNetworkListBean socialNetworks = UtilSerialiser.readValue(
            response.readEntity(String.class),
            SocialNetworkListBean.class
        );
        response.close();
        return socialNetworks;
    }

    public int closeSocialNetwork(String socialNetworkName, String pseudo) {
        Response response = restService.path("socialnetwork").path(socialNetworkName).path("close")
                .queryParam("pseudo", pseudo).request().delete();
        var status = response.getStatus();
		response.close();
		return status;
    }

    public int addMember(String member, String moderator, String socialNetworkName) {
        Response response = restService.path("socialnetwork/" + socialNetworkName + "/add_member")
                .queryParam("moderator", moderator).request().put(Entity.text(member));
        var status = response.getStatus();
		response.close();
		return status;
    }

    public UserListBean listMembers(String socialNetworkName) throws Exception {
        Response response = restService.path("socialnetwork").path(socialNetworkName)
                .path("members").request().get();
        UserListBean users = UtilSerialiser.readValue(
            response.readEntity(String.class),
            UserListBean.class
        );
        response.close();
        return users;
    }

    public UserListBean listModerators(String socialNetworkName) throws Exception {
        Response response = restService.path("socialnetwork").path(socialNetworkName)
                .path("moderators").request().get();
        UserListBean users = UtilSerialiser.readValue(
            response.readEntity(String.class),
            UserListBean.class
        );
        response.close();
        return users;
    }

    public int postMessage(
        String author, String content, String socialNetworkName,
        Instant instant
    ) throws Exception {
        PostMessageCommand command =
            new PostMessageCommand(author, socialNetworkName, content, instant);
        Response response = restService.path("participation/post").request()
                .put(Entity.text(UtilSerialiser.writeValueAsString(command)));
        var status = response.getStatus();
		response.close();
		return status;
    }

    public NewMessages readLatestMessages(String pseudo, String socialNetworkName) throws Exception {
        Response response = restService.path("participation").path(socialNetworkName).path("read")
                .request().post(Entity.text(pseudo));
        NewMessages newMessages = UtilSerialiser.readValue(
            response.readEntity(String.class),
            NewMessages.class
        );
        response.close();
        return newMessages;
    }

    public int moderateMessage(
        String pseudo, String socialNetworkName, Instant instant, boolean decision
    ) throws Exception {
        ModerateMessageCommand command =
                new ModerateMessageCommand(pseudo, socialNetworkName, instant, decision);
        Response response = restService.path("participation").path(socialNetworkName).path("moderate")
                .request().post(Entity.text(UtilSerialiser.writeValueAsString(command)));
        var status = response.getStatus();
		response.close();
		return status;
    }
}
