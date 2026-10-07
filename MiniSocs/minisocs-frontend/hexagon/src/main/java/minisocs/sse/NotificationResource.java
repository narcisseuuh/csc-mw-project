package minisocs.sse;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

import com.fasterxml.jackson.core.JsonProcessingException;

import jakarta.annotation.PostConstruct;
import jakarta.inject.Singleton;
import jakarta.ws.rs.BadRequestException;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.Response.Status;
import jakarta.ws.rs.sse.Sse;
import jakarta.ws.rs.sse.SseBroadcaster;
import jakarta.ws.rs.sse.SseEventSink;
import minisocs.api.constants.NewMessageNotificationStrategy;
import minisocs.api.port.driven.fornotifying.Notification;
import minisocs.common.UtilSerialiser;

@Singleton
@Path("/notification/")
public class NotificationResource {
    private static NotificationResource instance;
    private static Sse sse;
    private Map<String, SseBroadcaster> broadcastersForModeration;
    private Map<String, SseBroadcaster> broadcastersForImmediateNotif;
    private Map<String, SseBroadcaster> broadcastersForDailyNotif;

    public NotificationResource(@Context final Sse sse) {
        NotificationResource.sse = sse;
        broadcastersForModeration = new HashMap<>();
        broadcastersForImmediateNotif = new HashMap<>();
        broadcastersForDailyNotif = new HashMap<>();
    }

    @PostConstruct
    public void init() {
        NotificationResource.instance = this;
    }

    public static NotificationResource getNotificationResource() {
        return instance;
    }

    @POST
    @Path("create")
    public Response createSocialNetwork(
        @QueryParam("snname") String socialNetwork
    ) {
        broadcastersForModeration.put(socialNetwork, sse.newBroadcaster());
        broadcastersForImmediateNotif.put(socialNetwork, sse.newBroadcaster());
        broadcastersForDailyNotif.put(socialNetwork, sse.newBroadcaster());
        return Response.status(Status.OK).build();
    }

    @GET
    @Path("registermoderator")
    @Produces("text/event-stream")
    public void registerModerator(
        @QueryParam("snname") String socialNetwork,
        @Context SseEventSink eventSink
    ) {
        broadcasterFor(broadcastersForModeration, socialNetwork).register(eventSink);
    }

    @GET
    @Path("register")
    @Produces("text/event-stream")
    public void register(
        @QueryParam("snname") String socialNetwork,
        @QueryParam("strategy") String strategy,
        @Context SseEventSink eventSink
    ) {
        try {
            NewMessageNotificationStrategy notificationStrategy =
                UtilSerialiser.readValue(strategy, NewMessageNotificationStrategy.class);
            if (notificationStrategy == NewMessageNotificationStrategy.IMMEDIATE) {
                broadcasterFor(broadcastersForImmediateNotif, socialNetwork).register(eventSink);
            } else if (notificationStrategy == NewMessageNotificationStrategy.DAILY) {
                broadcasterFor(broadcastersForDailyNotif, socialNetwork).register(eventSink);
            } else {
                eventSink.close();
            }
        } catch (IOException ex) {
            throw new BadRequestException("encountered error: " + ex.getLocalizedMessage());
        }
    }

    public void notify(final String socialNetwork, final Notification notification) {
        if (notification == null) {
            throw new IllegalArgumentException("notification cannot be null");
        }
        SseBroadcaster broadcaster = switch (notification.type()) {
        case MODERATION_REQUEST -> broadcastersForModeration.get(socialNetwork);
        case NEW_MESSAGE -> broadcastersForImmediateNotif.get(socialNetwork);
        case NEW_MESSAGES -> broadcastersForDailyNotif.get(socialNetwork);
        default -> null;
        };
        if (broadcaster == null) {
            return;
        }
        final String content;
        try {
            content = UtilSerialiser.writeValueAsString(notification);
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("cannot serialize notification", exception);
        }
        broadcaster.broadcast(sse.newEventBuilder().data(String.class, content).build());
    }

    private static SseBroadcaster broadcasterFor(final Map<String, SseBroadcaster> broadcasters,
            final String socialNetwork) {
        var broadcaster = broadcasters.get(socialNetwork);
        if (broadcaster == null) {
            throw new BadRequestException("social network has not been created: " + socialNetwork);
        }
        return broadcaster;
    }
}
