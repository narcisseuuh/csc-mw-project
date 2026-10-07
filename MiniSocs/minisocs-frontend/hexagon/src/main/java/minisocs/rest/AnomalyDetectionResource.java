package minisocs.rest;

import com.fasterxml.jackson.core.JsonProcessingException;

import anomalydetection.common.UtilSerialiser;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.Response.Status;
import minisocs.api.exceptions.UnfeasibleOperation;
import minisocs.api.port.driving.forrequestingminisocs.commands.AddAnomalyDetectionCommand;

@Path("/anomaly/")
@Consumes({ MediaType.TEXT_PLAIN })
public class AnomalyDetectionResource extends AbstractResource {
    
    public AnomalyDetectionResource() {
        super();
    }

    @PUT
    @Path("add")
    public Response addAnomalyDetection(final String anomalyDetection) {
        try {
          AddAnomalyDetectionCommand anomalyDetectionCommand =
            UtilSerialiser.readValue(anomalyDetection, AddAnomalyDetectionCommand.class);
          accessApplicationFacade().addAnAnomalyDetectionType(anomalyDetectionCommand);;
        } catch (IllegalArgumentException | JsonProcessingException | UnfeasibleOperation e) {
            return Response.status(Status.BAD_REQUEST).entity(e.getLocalizedMessage()).build();
        }
        return Response.status(Status.OK).build();
    }
}
