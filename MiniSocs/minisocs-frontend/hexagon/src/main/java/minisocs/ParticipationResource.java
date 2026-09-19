package minisocs;

import minisocs.api.exceptions.UnfeasibleOperation;
import minisocs.api.port.driving.forrequestingminisocs.commands.PostMessageCommand;
import minisocs.common.UtilSerialiser;

import com.fasterxml.jackson.core.JsonProcessingException;

// Defined in jsr311
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;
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
}