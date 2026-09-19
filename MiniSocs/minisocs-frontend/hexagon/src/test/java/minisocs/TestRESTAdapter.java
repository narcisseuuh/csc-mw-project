package minisocs;

import java.io.IOException;
import java.net.URI;
import java.util.concurrent.TimeUnit;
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
import minisocs.api.port.driving.forrequestingminisocs.commands.CreateSocialNetworkCommand;
import minisocs.api.port.driving.forrequestingminisocs.commands.PostMessageCommand;
import minisocs.common.UtilSerialiser;

class TestRESTAdapter {
	private String baseURI = null;
	private HttpServer server = null;
	private Client client = null;
	private WebTarget service = null;
    private MiniSocs miniSocs = null;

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
      AddUserCommand user = new AddUserCommand(
        "pseudo", "name1", "firstName1", "bon@courriel.fr",
        NewMessageNotificationStrategy.IMMEDIATE
      );
      Awaitility.await().until(() -> {
        try {
          var response = service.path("/user/add").request().post(
            Entity.text(UtilSerialiser.writeValueAsString(user))
          );
          Assertions.assertEquals(Response.Status.OK.getStatusCode(), response.getStatus());
          return true;
        } catch (Exception ex) {
          return false;
        }
      });
    }

    @Test
    void createSocialNetworkTest() {
      AddUserCommand user = new AddUserCommand(
        "pseudo", "name1", "firstName1", "bon@courriel.fr",
        NewMessageNotificationStrategy.IMMEDIATE
      );
      Awaitility.await().until(() -> {
        try {
          var response = service.path("/user/add").request().post(
            Entity.text(UtilSerialiser.writeValueAsString(user))
          );
          Assertions.assertEquals(Response.Status.OK.getStatusCode(), response.getStatus());
          return true;
        } catch (Exception ex) {
          return false;
        }
      });
      CreateSocialNetworkCommand socialNetwork =
        new CreateSocialNetworkCommand(user.pseudo(), "nameSN");
      Awaitility.await().until(() -> {
        try {
          var response = service.path("/socialnetwork/create").request().post(
            Entity.text(UtilSerialiser.writeValueAsString(socialNetwork))
          );
          Assertions.assertEquals(Response.Status.OK.getStatusCode(), response.getStatus());
          return true;
        } catch (Exception ex) {
          return false;
        }
      });
    }

    @Test
    void postMessageTest() {
      AddUserCommand user = new AddUserCommand(
        "pseudo", "name1", "firstName1", "bon@courriel.fr",
        NewMessageNotificationStrategy.IMMEDIATE
      );
      Awaitility.await().until(() -> {
        try {
          var response = service.path("/user/add").request().post(
            Entity.text(UtilSerialiser.writeValueAsString(user))
          );
          Assertions.assertEquals(Response.Status.OK.getStatusCode(), response.getStatus());
          return true;
        } catch (Exception ex) {
          return false;
        }
      });
      CreateSocialNetworkCommand socialNetwork =
        new CreateSocialNetworkCommand(user.pseudo(), "nameSN");
      Awaitility.await().until(() -> {
        try {
          var response = service.path("/socialnetwork/create").request().post(
            Entity.text(UtilSerialiser.writeValueAsString(socialNetwork))
          );
          Assertions.assertEquals(Response.Status.OK.getStatusCode(), response.getStatus());
          return true;
        } catch (Exception ex) {
          return false;
        }
      });
      PostMessageCommand message = new PostMessageCommand(
        user.pseudo(), socialNetwork.nameSN(), "message", Instant.now()
      );
      Awaitility.await().until(() -> {
        try {
          var response = service.path("/participation/post").request().put(
            Entity.text(UtilSerialiser.writeValueAsString(message))
          );
          Assertions.assertEquals(Response.Status.OK.getStatusCode(), response.getStatus());
          return true;
        } catch (Exception ex) {
          return false;
        }
      });
    }
}