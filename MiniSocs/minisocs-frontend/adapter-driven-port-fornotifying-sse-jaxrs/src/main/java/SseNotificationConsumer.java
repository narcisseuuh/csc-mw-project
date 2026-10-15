package minisocs.sse;

import java.util.function.Consumer;

import jakarta.ws.rs.client.WebTarget;
import jakarta.ws.rs.sse.InboundSseEvent;
import jakarta.ws.rs.sse.SseEventSource;
import minisocs.api.constants.NewMessageNotificationStrategy;
import minisocs.api.port.driven.fornotifying.Notification;
import minisocs.api.port.driven.fornotifying.NotificationConsumer;
import minisocs.common.UtilSerialiser;

public final class SseNotificationConsumer implements NotificationConsumer, AutoCloseable {
    private final SseEventSource source;
    private final Consumer<Notification> onEvent;
    private final Consumer<Throwable> onError;
    private final Runnable onComplete;

        public SseNotificationConsumer(final WebTarget webTarget, final String socialNetwork,
            final NewMessageNotificationStrategy strategy, final Consumer<Notification> onEvent,
            final Consumer<Throwable> onError, final Runnable onComplete) {
        this.onEvent = java.util.Objects.requireNonNull(onEvent, "onEvent cannot be null");
        this.onError = onError == null ? throwable -> { } : onError;
        this.onComplete = onComplete == null ? () -> { } : onComplete;
        WebTarget target = webTarget.path("notification/register")
                .queryParam("snname", socialNetwork)
            .queryParam("strategy", serializeStrategy(strategy));
        source = SseEventSource.target(target).build();
        source.register(this::receive, this::onError, this::onComplete);
        source.open();
    }

    public SseNotificationConsumer(final WebTarget webTarget, final String socialNetwork,
            final NewMessageNotificationStrategy strategy, final Consumer<Notification> onEvent) {
        this(webTarget, socialNetwork, strategy, onEvent, null, null);
    }

    private static String serializeStrategy(final NewMessageNotificationStrategy strategy) {
        try {
            return UtilSerialiser.writeValueAsString(strategy);
        } catch (Exception exception) {
            throw new IllegalStateException("cannot serialize notification strategy", exception);
        }
    }

    private SseNotificationConsumer(final SseEventSource source, final Consumer<Notification> onEvent,
            final Consumer<Throwable> onError, final Runnable onComplete) {
        this.source = source;
        this.onEvent = java.util.Objects.requireNonNull(onEvent, "onEvent cannot be null");
        this.onError = onError == null ? throwable -> { } : onError;
        this.onComplete = onComplete == null ? () -> { } : onComplete;
        source.register(this::receive, this::onError, this::onComplete);
    }

    public static SseNotificationConsumer forModerator(final WebTarget webTarget,
            final String socialNetwork, final Consumer<Notification> onEvent,
            final Consumer<Throwable> onError, final Runnable onComplete) {
        WebTarget target = webTarget.path("notification/registermoderator")
                .queryParam("snname", socialNetwork);
        SseEventSource source = SseEventSource.target(target).build();
        SseNotificationConsumer consumer = new SseNotificationConsumer(source, onEvent, onError, onComplete);
        source.open();
        return consumer;
    }

    public static SseNotificationConsumer forModerator(final WebTarget webTarget,
            final String socialNetwork, final Consumer<Notification> onEvent) {
        return forModerator(webTarget, socialNetwork, onEvent, null, null);
    }

    private void receive(final InboundSseEvent event) {
        try {
            onEvent(UtilSerialiser.readValue(event.readData(), Notification.class));
        } catch (Exception exception) {
            onError(exception);
        }
    }

    @Override
    public void onEvent(final Notification notification) {
        onEvent.accept(notification);
    }

    @Override
    public void onError(final Throwable throwable) {
        if (onError != null) {
            onError.accept(throwable);
        }
    }

    @Override
    public void onComplete() {
        if (onComplete != null) {
            onComplete.run();
        }
    }

    @Override
    public void close() {
        source.close();
    }
}