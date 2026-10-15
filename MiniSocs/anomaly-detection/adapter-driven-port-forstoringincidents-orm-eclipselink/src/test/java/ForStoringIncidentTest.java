package anomalydetection;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

import java.time.Instant;
import java.util.List;
import java.util.concurrent.TimeUnit;

import org.awaitility.Awaitility;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import anomalydetection.api.constants.AnomalyType;
import anomalydetection.api.constants.ORMEclipseLink;
import anomalydetection.api.port.driven.forstoringincidents.model.AnomalyDetectionIncident;

public class ForStoringIncidentTest {
    private static ForStoringIncidents incidentsDB;
    private static DBServer derbyServer;
    private List<String> pseudos = List.of(
        "pseudo1", "pseudo2", "pseudo3", "pseudo4"
    );
    private List<String> socialNetworks = List.of(
        "socialNetwork1", "socialNetwork2"
    );
    private List<String> contents = List.of(
        "content number 1",
        "content number 2",
        "content number 3",
        "content number 4"
    );

    @BeforeAll
	static void setUp() {
        Awaitility.setDefaultPollDelay(50, TimeUnit.MILLISECONDS);
		Awaitility.setDefaultPollInterval(100, TimeUnit.MILLISECONDS);
		Awaitility.setDefaultTimeout(5, TimeUnit.SECONDS);
        derbyServer = new DBServer("localhost", ORMEclipseLink.NETWORKSERVER_PORT);
        derbyServer.start();
		// Use ping() to wait for the Network Server to come up
		Awaitility.await().until(() -> {
			try {
				derbyServer.ping();
			} catch (Exception ex) {
				return false;
			}
			return true;
		});
		// activate tracing
		derbyServer.trace(true);
		System.out.println("Derby Network Server now running");
		/* End - network server started */
		incidentsDB = new ForStoringIncidents(derbyServer);
    }

    @AfterAll
    static void tearDown() {
        try {
            incidentsDB.close();
        } catch (Exception ex) {
            System.out.println("failed to close façade: " + ex.getLocalizedMessage());
        }
    }

    @Test
    void testIncidentsRetrieval() {
        incidentsDB.deleteAllIncidents();
        for (int i = 0 ; i < pseudos.size() ; i += 1) {
            var incident = new AnomalyDetectionIncident();
            incident.setId(0);
            incident.setInstant(Instant.now().toString());
            incident.setPseudo(pseudos.get(i));
            incident.setSnname(socialNetworks.get(0));
            incident.setContent(contents.get(i));
            incident.setType(AnomalyType.INAPPROPRIATE_VOCABULARY.toString());
            incidentsDB.storeIncident(incident);
        }
        assertEquals(4, incidentsDB.getIncidents().size());
    }

    @Test
    void testIncidentsDeletion() {
        incidentsDB.deleteAllIncidents();
        for (int i = 0 ; i < pseudos.size() ; i += 1) {
            var incident = new AnomalyDetectionIncident();
            incident.setId(0);
            incident.setInstant(Instant.now().toString());
            incident.setPseudo(pseudos.get(i));
            incident.setSnname(socialNetworks.get(0));
            incident.setContent(contents.get(i));
            incident.setType(AnomalyType.INAPPROPRIATE_VOCABULARY.toString());
            incidentsDB.storeIncident(incident);
        }
        assertEquals(4, incidentsDB.getIncidents().size());
        incidentsDB.deleteAllIncidents();
        assertEquals(0, incidentsDB.getIncidents().size());
    }

    @Test
    void testIncidentsRetrievalForPseudo() {
        incidentsDB.deleteAllIncidents();
        for (int i = 0 ; i < pseudos.size()-1 ; i += 1) {
            var incident = new AnomalyDetectionIncident();
            incident.setId(0);
            incident.setInstant(Instant.now().toString());
            incident.setPseudo(pseudos.get(i));
            incident.setSnname(socialNetworks.get(0));
            incident.setContent(contents.get(i));
            incident.setType(AnomalyType.INAPPROPRIATE_VOCABULARY.toString());
            incidentsDB.storeIncident(incident);
        }
        assertNotEquals(0, incidentsDB.getIncidentsOfUser(pseudos.get(0)).size());
        assertEquals(0, incidentsDB.getIncidentsOfUser(pseudos.get(pseudos.size()-1)).size());
    }

    @Test
    void testIncidentsRetrievalForSnname() {
        incidentsDB.deleteAllIncidents();
        for (int i = 0 ; i < pseudos.size() ; i += 1) {
            var incident = new AnomalyDetectionIncident();
            incident.setId(0);
            incident.setInstant(Instant.now().toString());
            incident.setPseudo(pseudos.get(i));
            incident.setSnname(socialNetworks.get(0));
            incident.setContent(contents.get(i));
            incident.setType(AnomalyType.INAPPROPRIATE_VOCABULARY.toString());
            incidentsDB.storeIncident(incident);
        }
        assertNotEquals(0, incidentsDB.getIncidentsInSocialNetwork(socialNetworks.get(0)).size());
        assertEquals(0, incidentsDB.getIncidentsInSocialNetwork(socialNetworks.get(1)).size());
    }
}
