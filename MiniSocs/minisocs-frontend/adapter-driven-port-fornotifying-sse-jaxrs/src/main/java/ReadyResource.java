package minisocs.sse;

import jakarta.annotation.PostConstruct;
import jakarta.inject.Singleton;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.Response.Status;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.sse.Sse;

@Singleton
@Path("/")
@Produces({ MediaType.TEXT_PLAIN })
public class ReadyResource {
    private static ReadyResource instance;

    public ReadyResource(@Context final Sse sse) {}

    @PostConstruct
    public void init() {
        ReadyResource.instance = this;
    }

    public static ReadyResource getReadyResource() {
        return instance;
    }

    @GET
    @Path("isready")
    public Response isReady() {
        return Response.status(Status.OK).entity("isready").build();
    }
}
