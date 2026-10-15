/**
This file is part of the course CSC5002.

The course material is free software: you can redistribute it and/or modify
it under the terms of the GNU Lesser General Public License as published by
the Free Software Foundation, either version 3 of the License, or
(at your option) any later version.
*/

package anomalydetection.api.port.driven.foralerting.api;

import java.io.IOException;

/**
 * Driven port used by the anomaly-detection hexagon to publish detected
 * anomalies.
 */
public interface ForAlertingAPI {
	/**
	 * Publishes a serialized event.
	 *
	 * @param message the serialized event.
	 * @param eventName the event type used to build the routing key.
	 * @throws IOException when publication fails.
	 */
	void publish(String message, String eventName) throws IOException;
}
