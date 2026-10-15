package minisocs;

import java.io.IOException;
import java.net.URI;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Arrays;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;
import java.time.Instant;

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
import minisocs.api.port.driving.forrequestingminisocs.commands.AddUserCommand;
import minisocs.api.port.driving.forrequestingminisocs.commands.Command;
import minisocs.api.port.driving.forrequestingminisocs.commands.CreateSocialNetworkCommand;
import minisocs.api.port.driving.forrequestingminisocs.commands.ModerateMessageCommand;
import minisocs.api.port.driving.forrequestingminisocs.commands.PostMessageCommand;
import minisocs.api.port.driving.forrequestingminisocs.returnvalues.NewMessage;
import minisocs.api.port.driving.forrequestingminisocs.returnvalues.NewMessages;
import minisocs.api.port.driving.forrequestingminisocs.returnvalues.SocialNetworkReturnValue;
import minisocs.api.port.driving.forrequestingminisocs.returnvalues.UserReturnValue;
import minisocs.api.beans.SocialNetworkListBean;
import minisocs.api.beans.UserListBean;
import minisocs.common.UtilSerialiser;
import minisocs.rest.AbstractResource;
import minisocs.rest.ParticipationResource;
import minisocs.rest.ReadyResource;
import minisocs.rest.SocialNetworkResource;
import minisocs.rest.UserResource;

class TestRESTAdapter {
	private String baseURI = null;
	private HttpServer server = null;
	private Client client = null;
	private WebTarget service = null;
  private MiniSocsAPI miniSocs = null;
  private List<UserReturnValue> users = List.of(
    new UserReturnValue("pseudo1", "name1", "firstName1", "email1@courriel.fr", NewMessageNotificationStrategy.DAILY),
    new UserReturnValue("pseudo2", "name2", "firstName2", "email2@courriel.fr", NewMessageNotificationStrategy.DAILY),
    new UserReturnValue("pseudo3", "name3", "firstName3", "email3@courriel.fr", NewMessageNotificationStrategy.DAILY),
    new UserReturnValue("pseudo4", "name4", "firstName4", "email4@courriel.fr", NewMessageNotificationStrategy.DAILY)
  );
  private List<SocialNetworkReturnValue> socialNetworks = List.of(
    new SocialNetworkReturnValue("socialNetwork1"),
    new SocialNetworkReturnValue("socialNetwork2")
  );
  private List<String> messages = List.of(
    "message1",
    "message2",
    "message3",
    "message4"
  );

	@BeforeEach
	void setUp() throws IOException {
		Awaitility.setDefaultPollDelay(100, TimeUnit.MILLISECONDS);
		Awaitility.setDefaultPollInterval(200, TimeUnit.MILLISECONDS);
		Awaitility.setDefaultTimeout(5, TimeUnit.SECONDS);
    miniSocs = new MiniSocs(null);
    AbstractResource.setApplicationFacade(miniSocs);
		var host = "localhost";
		var port = "8083";
		baseURI = "http://" + host + ":" + port + "/MyServer";
		// create a new instance of a Grizzly HTTP server
		var rc = new ResourceConfig().packages(
      UserResource.class.getPackageName(),
			SocialNetworkResource.class.getPackageName(),
			ReadyResource.class.getPackageName(),
			ParticipationResource.class.getPackageName()
    );
		server = GrizzlyHttpServerFactory.createHttpServer(URI.create(baseURI), rc);
		server.start();
		// wait until the server is started
		Awaitility.await().until(server::isStarted);
		// create a new instance of an HTTP client
		client = ClientBuilder.newClient();
		service = client.target(baseURI);
	}

	@AfterEach
	void tearDown() {
		if (client != null) {
			client.close();
		}
		if (server != null) {
			server.shutdown();
		}
		service = null;
	}

  /**
   * Generic pattern for checking POST endpoint responses.
   * @param endpoint : the POST endpoint we want to verify,
   * @param command : the command to send to the endpoint,
   * @param check : the function ensuring correct behavior,
   * @param clazz : the class instance to pass to readValue,
   * @param T : represents the type of the query's answer,
   */
  <T> void checkPostEndpointResponse(
    String endpoint, Command command,
    Class<T> clazz,
    Consumer<T> check
  ) {
    Awaitility.await().until(() -> {
      try {
        var response = service.path(endpoint).request().post(
          Entity.text(UtilSerialiser.writeValueAsString(command))
        );
        if (!response.hasEntity()) return false;
        T contentResponse =
          UtilSerialiser.readValue(
            response.readEntity(String.class),
            clazz
          );
        Assertions.assertEquals(Response.Status.OK.getStatusCode(), response.getStatus());
        check.accept(contentResponse);
        return true;
      } catch (Exception ex) {
        return false;
      }
    });
  }

  /**
   * Variant of checkPostEndpointResponse with String body.
   */
  <T> void checkPostEndpointResponse(
    String endpoint, String body,
    Class<T> clazz,
    Consumer<T> check
  ) {
    Awaitility.await().until(() -> {
      try {
        var response = service.path(endpoint).request().post(
          Entity.text(body)
        );
        if (!response.hasEntity()) return false;
        T contentResponse =
          UtilSerialiser.readValue(
            response.readEntity(String.class),
            clazz
          );
        Assertions.assertEquals(Response.Status.OK.getStatusCode(), response.getStatus());
        check.accept(contentResponse);
        return true;
      } catch (Exception ex) {
        return false;
      }
    });
  }

  void checkDeleteEndpointResponse(String endpoint, Map<String, String> queryParams) {
    Awaitility.await().until(() -> {
      WebTarget target = service.path(endpoint);
      if (queryParams != null) {
        for (Map.Entry<String, String> entry : queryParams.entrySet()) {
          if (entry.getValue() != null) {
            target = target.queryParam(entry.getKey(), entry.getValue());
          }
        }
      }
      try {
        var response = target.request().delete();
        Assertions.assertEquals(Response.Status.OK.getStatusCode(), response.getStatus());
        return true;
      } catch (Exception ex) {
        return false;
      }
    });
  }

  void checkPutEndpointResponse(String endpoint, String body, Map<String, String> queryParams) {
    Awaitility.await().until(() -> {
      WebTarget target = service.path(endpoint);
      if (queryParams != null) {
        for (Map.Entry<String, String> entry : queryParams.entrySet()) {
          if (entry.getValue() != null) {
            target = target.queryParam(entry.getKey(), entry.getValue());
          }
        }
      }
      try {
        var response = target.request().put(Entity.text(body));
        Assertions.assertEquals(Response.Status.OK.getStatusCode(), response.getStatus());
        return true;
      } catch (Exception ex) {
        return false;
      }
    });
  }

  /**
   * Generic pattern for checking GET endpoint responses.
   * @param endpoint : the GET endpoint we want to verify,
   * @param command : the command to send to the endpoint,
   * @param check : the function ensuring correct behavior,
   * @param clazz : the class instance to pass to readValue,
   * @param T : represents the type of the query's answer,
   */
  <T> void checkGetEndpointResponse(
    String endpoint,
    Class<T> clazz,
    Consumer<T> check
  ) {
    Awaitility.await().until(() -> {
      try {
        var response = service.path(endpoint).request().get();
        if (!response.hasEntity()) return false;
        T contentResponse =
          UtilSerialiser.readValue(
            response.readEntity(String.class),
            clazz
          );
        Assertions.assertEquals(Response.Status.OK.getStatusCode(), response.getStatus());
        check.accept(contentResponse);
        return true;
      } catch (Exception ex) {
        return false;
      }
    });
  }

  void addUser(UserReturnValue user) {
    AddUserCommand userCommand = new AddUserCommand(
      user.pseudo(), user.name(), user.firstName(), user.email(),
      user.strategy()
    );
    Awaitility.await().until(() -> {
      try {
        var response = service.path("/user/add").request().post(
          Entity.text(UtilSerialiser.writeValueAsString(userCommand))
        );
        Assertions.assertEquals(Response.Status.OK.getStatusCode(), response.getStatus());
        return true;
      } catch (Exception ex) {
        return false;
      }
    });
  }

  void deactivateUser(UserReturnValue user) {
    checkDeleteEndpointResponse("/user/" + user.pseudo() + "/deactivate", null);
  }

  void addSocialNetwork(SocialNetworkReturnValue socialNetwork, String pseudo) {
    CreateSocialNetworkCommand socialNetworkCommand =
        new CreateSocialNetworkCommand(pseudo, socialNetwork.name());
    Awaitility.await().until(() -> {
      try {
        var response = service.path("/socialnetwork/create").request().post(
          Entity.text(UtilSerialiser.writeValueAsString(socialNetworkCommand))
        );
        Assertions.assertEquals(Response.Status.OK.getStatusCode(), response.getStatus());
        return true;
      } catch (Exception ex) {
        return false;
      }
    });
  }

  void deactivateSocialNetwork(SocialNetworkReturnValue socialNetwork, String pseudo) {
    checkDeleteEndpointResponse("/socialnetwork/" + socialNetwork.name() + "/close", Map.of("pseudo", pseudo));
  }

  void addMessage(
    UserReturnValue user, SocialNetworkReturnValue socialNetwork,
    String message, Instant timestamp
  ) {
    PostMessageCommand messageCommand = new PostMessageCommand(
      user.pseudo(), socialNetwork.name(), message, timestamp
    );
    Awaitility.await().until(() -> {
      try {
        var response = service.path("/participation/post").request().put(
          Entity.text(UtilSerialiser.writeValueAsString(messageCommand))
        );
        Assertions.assertEquals(Response.Status.OK.getStatusCode(), response.getStatus());
        return true;
      } catch (Exception ex) {
        return false;
      }
    });
  }

  void moderateMessage(
    UserReturnValue moderator, SocialNetworkReturnValue socialNetwork,
    Instant instant, boolean decision
  ) {
    ModerateMessageCommand moderateCommand =
      new ModerateMessageCommand(
        moderator.pseudo(), socialNetwork.name(),
        instant, decision
      );
    Awaitility.await().until(() -> {
      try {
        var response = service.path(
          "/participation/" + socialNetwork.name() + "/moderate"
        ).request().post(
          Entity.text(UtilSerialiser.writeValueAsString(moderateCommand))
        );
        Assertions.assertEquals(Response.Status.OK.getStatusCode(), response.getStatus());
        return true;
      } catch (Exception ex) {
        return false;
      }
    });
  }

  void addSocialNetworkMember(
    SocialNetworkReturnValue socialNetwork,
    UserReturnValue user,
    UserReturnValue moderator
  ) {
    checkPutEndpointResponse(
      "/socialnetwork/" + socialNetwork.name() + "/add_member",
      user.pseudo(),
      Map.of("moderator", moderator.pseudo())
    );
  }

  void latestMessagesContains(
    UserReturnValue user, SocialNetworkReturnValue socialNetwork,
    List<String> messages
  ) {
    checkPostEndpointResponse(
      "/participation/" + socialNetwork.name() + "/read", user.pseudo(), NewMessages.class,
      (NewMessages msgs) -> {
        List<String> addedMessagesContent =
          Arrays.asList(msgs.newMessages())
          .stream()
          .map(NewMessage::content)
          .toList();
        for (String message : messages) {
          Assertions.assertTrue(addedMessagesContent.contains(message));
        }
      }
    );
  }

  @Test
  void isReadyTest() {
    Awaitility.await().until(() -> {
      try {
        var response = service.path("/isready").request().get();
        Assertions.assertEquals(Response.Status.OK.getStatusCode(), response.getStatus());
        var ok = response.readEntity(String.class);
        return ok.equals("isready");
      } catch (Exception ex) {
        return false;
      }
    });
  }

  @Test
  void createUserTest() {
    UserReturnValue user = users.get(0);

    addUser(user);
  }

  @Test
  void createSocialNetworkTest() {
    UserReturnValue user = users.get(0);

    SocialNetworkReturnValue socialNetwork = socialNetworks.get(0);
    addUser(user);
    addSocialNetwork(socialNetwork, user.pseudo());
  }

  @Test
  void postMessageTest() {
    UserReturnValue user = users.get(0);
    SocialNetworkReturnValue socialNetwork = socialNetworks.get(0);
    String message = messages.get(0);

    addUser(user);
    addSocialNetwork(socialNetwork, user.pseudo());
    addMessage(user, socialNetwork, message, Instant.now());
  }

  @Test
  void listUsersTest() {
    for (UserReturnValue user : users) {
      addUser(user);
    }
    checkGetEndpointResponse(
      "/user/list", UserListBean.class,
      (UserListBean addedUsersBean) -> {
        List<UserReturnValue> addedUsers = addedUsersBean.users();
        Assertions.assertEquals(
          users, addedUsers.stream().sorted(Comparator.comparing(UserReturnValue::pseudo)).toList()
        );
      }
    );
  }

  @Test
  void listSocialNetworksTest() {
    UserReturnValue moderator = users.get(0);

    addUser(moderator);
    for (SocialNetworkReturnValue socialNetwork : socialNetworks) {
      addSocialNetwork(socialNetwork, moderator.pseudo());
    }
    checkGetEndpointResponse(
      "/socialnetwork/list", SocialNetworkListBean.class,
      (SocialNetworkListBean socialNetworksBean) -> {
        List<SocialNetworkReturnValue> addedSocialNetworks = socialNetworksBean.socialNetworks();
        Assertions.assertEquals(
          socialNetworks, addedSocialNetworks.stream().sorted(Comparator.comparing(SocialNetworkReturnValue::name)).toList()
        );
      }
    );
  }

  @Test
  void deactivateUserTest() {
    UserReturnValue user = users.get(0);

    addUser(user);
    deactivateUser(user); // status 200 indicates it was succefully deleted
  }

  @Test
  void closeSocialNetworkTest() {
    UserReturnValue moderator = users.get(0);
    SocialNetworkReturnValue socialNetwork = socialNetworks.get(0);

    addUser(moderator);
    addSocialNetwork(socialNetwork, moderator.pseudo());
    deactivateSocialNetwork(socialNetwork, moderator.pseudo()); // status 200 indicates it was succefully closed
  }

  @Test
  void addSocialNetworkMemberTest() {
    UserReturnValue moderator = users.get(0);
    UserReturnValue user = users.get(1);
    SocialNetworkReturnValue socialNetwork = socialNetworks.get(0);

    addUser(moderator);
    addUser(user);
    addSocialNetwork(socialNetwork, moderator.pseudo());
    addSocialNetworkMember(socialNetwork, user, moderator);
  }

  @Test
  void listSocialNetworkMembersTest() {
    UserReturnValue moderator = users.get(0);
    UserReturnValue user = users.get(1);
    SocialNetworkReturnValue socialNetwork = socialNetworks.get(0);

    addUser(moderator);
    addUser(user);
    addSocialNetwork(socialNetwork, moderator.pseudo());
    addSocialNetworkMember(socialNetwork, user, moderator);
    checkGetEndpointResponse(
      "/socialnetwork/" + socialNetwork.name() + "/members",
      UserListBean.class,
      (UserListBean usersList) -> {
        List<UserReturnValue> members = usersList.users();
        Assertions.assertEquals(
          List.of(moderator, user),
          members.stream().sorted(
            Comparator.comparing(UserReturnValue::name)
          ).toList()
        );
      }
    );
  }

  @Test
  void listSocialNetworkModeratorsTest() {
    UserReturnValue moderator = users.get(0);
    UserReturnValue user = users.get(1);
    SocialNetworkReturnValue socialNetwork = socialNetworks.get(0);

    addUser(moderator);
    addUser(user);
    addSocialNetwork(socialNetwork, moderator.pseudo());
    addSocialNetworkMember(socialNetwork, user, moderator);
    checkGetEndpointResponse(
      "/socialnetwork/" + socialNetwork.name() + "/moderators",
      UserListBean.class,
      (UserListBean usersList) -> {
        List<UserReturnValue> moderators = usersList.users();
        Assertions.assertEquals(
          List.of(moderator),
          moderators.stream().sorted(
            Comparator.comparing(UserReturnValue::name)
          ).toList()
        );
      }
    );
  }

  @Test
  void readLatestMessagesTest() {
    UserReturnValue moderator = users.get(0);
    UserReturnValue user = users.get(1);
    SocialNetworkReturnValue socialNetwork = socialNetworks.get(0);

    addUser(moderator);
    addUser(user);
    addSocialNetwork(socialNetwork, moderator.pseudo());
    addSocialNetworkMember(socialNetwork, user, moderator);
    for (String message : messages) {
      addMessage(moderator, socialNetwork, message, Instant.now());
    }
    latestMessagesContains(user, socialNetwork, messages);
  }

  @Test
  void moderateMessageTest() {
    UserReturnValue moderator = users.get(0);
    UserReturnValue user1 = users.get(1);
    UserReturnValue user2 = new UserReturnValue(
      users.get(2).pseudo(), users.get(2).firstName(), users.get(2).name(),
      users.get(2).email(), NewMessageNotificationStrategy.NO_NOTIFICATION
    );
    String messageToDelete = messages.get(0);
    SocialNetworkReturnValue socialNetwork = socialNetworks.get(0);
    HashMap<String, Instant> messagesInstants = new HashMap<String, Instant>();

    addUser(moderator);
    addUser(user1);
    addUser(user2);
    addSocialNetwork(socialNetwork, moderator.pseudo());
    addSocialNetworkMember(socialNetwork, user1, moderator);
    addSocialNetworkMember(socialNetwork, user2, moderator);
    for (String message : messages) {
      Instant now = Instant.now();
      addMessage(user1, socialNetwork, message, now);
      messagesInstants.put(message, now);
    }
    Instant instantToRemove = messagesInstants.get(messageToDelete);
    messagesInstants.remove(messageToDelete);
    moderateMessage(moderator, socialNetwork, instantToRemove, false);
    for (Instant messageInstant : messagesInstants.values()) {
      moderateMessage(moderator, socialNetwork, messageInstant, true);
    }
    latestMessagesContains(
      user2, socialNetwork,
      messagesInstants.keySet().stream().sorted().toList()
    );
  }
}