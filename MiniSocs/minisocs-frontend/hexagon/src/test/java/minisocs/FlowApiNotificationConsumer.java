package minisocs;

import java.util.concurrent.Flow.Subscriber;
import java.util.concurrent.Flow.Subscription;

import minisocs.api.port.driven.fornotifying.Notification;
import minisocs.api.port.driven.fornotifying.NotificationConsumer;

public class FlowApiNotificationConsumer implements NotificationConsumer, Subscriber<Notification> {
	private Subscription subscription;
	private String userPseudo;
	private static int nbNotificationsReceived = 0;

	public FlowApiNotificationConsumer(final String userPseudo) {
		this.userPseudo = userPseudo;
	}

	public static int getNbNotificationsReceived() {
		return nbNotificationsReceived;
	}

	public static void resetNbNotificationsReceived() {
		nbNotificationsReceived = 0;
	}

	private static void incrementNbNotificationsReceived() {
		nbNotificationsReceived++;
	}

	@Override
	public void onSubscribe(final Subscription subscription) {
		this.subscription = subscription;
		subscription.request(1);
	}

	@Override
	public void onNext(final Notification notification) {
		System.out.println(userPseudo + ", new notification : type = " + notification.type()
				+ "; contents = " + notification.content());
		incrementNbNotificationsReceived();
		subscription.request(1);
	}

	@Override
	public void onError(final Throwable throwable) {
		throwable.printStackTrace();
	}

	@Override
	public void onComplete() {
		System.out.println("end of notification subscription");
	}

	@Override
	public void onEvent(final Notification notification) {
		onNext(notification);
	}
}