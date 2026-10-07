package anomalydetection;

import java.io.PrintWriter;
import java.net.InetAddress;

import org.apache.derby.drda.NetworkServerControl;

public class DBServer {
	private NetworkServerControl server;

	public DBServer(String hostname, int port) {
		try {
			server = new NetworkServerControl(InetAddress.getByName(hostname), port);
		} catch (Exception ex) {
			throw new RuntimeException(ex.getLocalizedMessage());
		}
	}

	public void start() {
		try {
			server.start(new PrintWriter(System.out));
		} catch (Exception ex) {
			throw new RuntimeException(ex.getLocalizedMessage());
		}
	}

	public void trace(boolean onoff) {
		try {
			server.trace(onoff);
		} catch (Exception e) {
			e.printStackTrace();
		}
	}

	public void ping() throws Exception {
		server.ping();
	}

	public void shutdown() throws Exception {
		server.shutdown();
	}
}
