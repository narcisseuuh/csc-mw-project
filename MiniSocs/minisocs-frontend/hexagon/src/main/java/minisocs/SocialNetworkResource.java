package minisocs;

import minisocs.api.exceptions.UnfeasibleOperation;
import minisocs.api.port.driving.forrequestingminisocs.commands.CreateSocialNetworkCommand;
import minisocs.common.UtilSerialiser;
import com.fasterxml.jackson.core.JsonProcessingException;

// Defined in jsr311
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.Response.Status;

@Path("/socialnetwork/")
@Consumes({ MediaType.TEXT_PLAIN })
@Produces({ MediaType.TEXT_PLAIN })
public class SocialNetworkResource extends AbstractResource {
  
  public SocialNetworkResource() {
    super();
  }

  @POST
  @Path("create")
  public Response createSocialNetwork(final String socialNetworkString) {
    try {
        CreateSocialNetworkCommand socialNetwork =
            UtilSerialiser.readValue(socialNetworkString, CreateSocialNetworkCommand.class);
        accessApplicationFacade().createSocialNetwork(socialNetwork);
    } catch (IllegalArgumentException | UnfeasibleOperation | JsonProcessingException e) {
        return Response.status(Status.BAD_REQUEST).entity(e.getLocalizedMessage()).build();
    }
    return Response.status(Status.OK).build();
  }
}