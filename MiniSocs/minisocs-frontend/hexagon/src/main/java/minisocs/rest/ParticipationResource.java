package minisocs.rest;

import minisocs.api.exceptions.UnfeasibleOperation;
import minisocs.api.port.driving.forrequestingminisocs.commands.ModerateMessageCommand;
import minisocs.api.port.driving.forrequestingminisocs.commands.PostMessageCommand;
import minisocs.api.port.driving.forrequestingminisocs.commands.ReadLatestMessagesCommand;
import minisocs.api.port.driving.forrequestingminisocs.returnvalues.NewMessages;
import minisocs.common.UtilSerialiser;

import com.fasterxml.jackson.core.JsonProcessingException;

// Defined in jsr311
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.Response.Status;

@Path("/participation/")
@Consumes({ MediaType.TEXT_PLAIN })
@Produces({ MediaType.TEXT_PLAIN })
public class ParticipationResource extends AbstractResource {
  
  public ParticipationResource() {
    super();
  }

  @PUT
  @Path("post")
  public Response postMessage(final String postMessageString) {
    try {
      PostMessageCommand postMessage =
          UtilSerialiser.readValue(postMessageString, PostMessageCommand.class);
      accessApplicationFacade().postMessage(postMessage);
    } catch (IllegalArgumentException | UnfeasibleOperation | JsonProcessingException e) {
      return Response.status(Status.BAD_REQUEST).entity(e.getLocalizedMessage()).build();
    }
    return Response.status(Status.OK).build();
  }

  @POST
  @Path("{socialnetwork}/read")
  public Response readMessages(
    @PathParam("socialnetwork") String socialNetwork, final String pseudo
  ) {
    try {
      ReadLatestMessagesCommand latestMessagesCommand =
        new ReadLatestMessagesCommand(pseudo, socialNetwork);
      NewMessages messages = accessApplicationFacade().readLatestMessages(latestMessagesCommand);
      return Response.status(Status.OK).entity(
        UtilSerialiser.writeValueAsString(messages)
      ).build();
    } catch (IllegalArgumentException | UnfeasibleOperation | JsonProcessingException e) {
      return Response.status(Status.BAD_REQUEST).entity(e.getLocalizedMessage()).build();
    }
  }

  @POST
  @Path("{socialnetwork}/moderate")
  public Response moderateMessage(
    @PathParam("socialnetwork") String socialNetwork,
    final String moderationCommand
  ) {
    try {
      ModerateMessageCommand moderateMessageCommand =
        UtilSerialiser.readValue(
          moderationCommand,
          ModerateMessageCommand.class
        );
      if (!socialNetwork.equals(moderateMessageCommand.nameSocialNetwork())) {
        throw new UnfeasibleOperation("incoherent body");
      }
      accessApplicationFacade().moderateMessage(moderateMessageCommand);
      return Response.status(Status.OK).build();
    } catch (IllegalArgumentException | UnfeasibleOperation | JsonProcessingException e) {
      return Response.status(Status.BAD_REQUEST).entity(e.getLocalizedMessage()).build();
    }
  }
}