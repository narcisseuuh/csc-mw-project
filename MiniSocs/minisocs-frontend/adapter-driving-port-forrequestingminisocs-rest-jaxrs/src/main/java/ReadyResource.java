package minisocs.rest;
// Defined in jsr311
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.Response.Status;

@Path("/")
@Produces({ MediaType.TEXT_PLAIN })
public class ReadyResource extends AbstractResource {

  public ReadyResource() {
    super();
  }

  @GET
  @Path("isready")
  public Response health() {
    return Response.status(Status.OK).entity("isready").build();
  }
}