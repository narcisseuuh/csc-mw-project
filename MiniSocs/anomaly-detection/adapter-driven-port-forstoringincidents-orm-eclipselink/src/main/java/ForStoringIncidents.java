package anomalydetection;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.awaitility.Awaitility;
import org.eclipse.persistence.config.PersistenceUnitProperties;
import org.eclipse.persistence.config.TargetServer;

import anomalydetection.api.constants.ORMEclipseLink;
import anomalydetection.api.port.driven.forstoringincidents.api.ForStoringIncidentsAPI;
import anomalydetection.api.port.driven.forstoringincidents.model.AnomalyDetectionIncident;
import anomalydetection.DBServer;
import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.Persistence;
import jakarta.persistence.spi.PersistenceUnitTransactionType;

public class ForStoringIncidents implements ForStoringIncidentsAPI, AutoCloseable {
    private static EntityManagerFactory factory;
    @SuppressWarnings("unused")
	private DBServer derbyServer;

    public ForStoringIncidents(DBServer derbyServer) {
        this.derbyServer = derbyServer;
		// Use ping() to wait for the Network Server to come up
		Awaitility.await().until(() -> {
			try {
				derbyServer.ping();
			} catch (Exception ex) {
				return false;
			}
			return true;
		});
		factory =
            Persistence.createEntityManagerFactory(
                ORMEclipseLink.PERSISTENCE_UNIT_NAME, configureJPA()
            );
    }

	private static Map<String, String> configureJPA() {
		Map<String, String> properties = new HashMap<>();
		properties.put(PersistenceUnitProperties.TRANSACTION_TYPE,
				PersistenceUnitTransactionType.RESOURCE_LOCAL.name());
		properties.put(PersistenceUnitProperties.JDBC_DRIVER, ORMEclipseLink.DERBY_CLIENT_DRIVER);
		properties.put(PersistenceUnitProperties.JDBC_URL,
			"jdbc:derby://localhost:"
            + ORMEclipseLink.NETWORKSERVER_PORT
            + ORMEclipseLink.LOCAL_PATH
            + ";create=true");
		properties.put(PersistenceUnitProperties.JDBC_USER, "test");
		properties.put(PersistenceUnitProperties.JDBC_PASSWORD, "test");
		properties.put(PersistenceUnitProperties.CONNECTION_POOL_MIN, "1");
		properties.put(PersistenceUnitProperties.LOGGING_LEVEL, "FINE");
		properties.put(PersistenceUnitProperties.LOGGING_PARAMETERS, "true");
		properties.put(PersistenceUnitProperties.TARGET_SERVER, TargetServer.None);
		properties.put(PersistenceUnitProperties.DDL_GENERATION, PersistenceUnitProperties.CREATE_ONLY);
		properties.put(PersistenceUnitProperties.DDL_GENERATION_MODE,
				PersistenceUnitProperties.DDL_DATABASE_GENERATION);
		properties.put(PersistenceUnitProperties.WEAVING, "static");
		return properties;
	}

    @Override
    public void storeIncident(AnomalyDetectionIncident incident) {
        if (incident.getPseudo() == null || incident.getPseudo().isBlank()) return;
        if (incident.getSnname() == null || incident.getSnname().isBlank()) return;
        var em = factory.createEntityManager();
		em.getTransaction().begin();
		em.persist(incident);
        em.getTransaction().commit();
		em.close();
    }

    @Override
    public List<AnomalyDetectionIncident> getIncidentsOfUser(String pseudo) {
        var em = factory.createEntityManager();
		em.getTransaction().begin();
		var query = em.createQuery(
			"select i from AnomalyDetectionIncident i WHERE i.pseudo = :pseudo",
			AnomalyDetectionIncident.class
		);
		query.setParameter("pseudo", pseudo);
		List<AnomalyDetectionIncident> res =
			query.getResultList();
		em.getTransaction().commit();
		em.close();
		return res;
    }

    @Override
    public List<AnomalyDetectionIncident> getIncidents() {
        var em = factory.createEntityManager();
		em.getTransaction().begin();
		var query = em.createQuery(
			"select i from AnomalyDetectionIncident i",
			AnomalyDetectionIncident.class
		);
		List<AnomalyDetectionIncident> res =
			query.getResultList();
		em.getTransaction().commit();
		em.close();
		return res;
    }

    @Override
    public List<AnomalyDetectionIncident> getIncidentsInSocialNetwork(String snName) {
    	var em = factory.createEntityManager();
		em.getTransaction().begin();
		var query = em.createQuery(
			"select i from AnomalyDetectionIncident i WHERE i.snname = :snname",
			AnomalyDetectionIncident.class
		);
		query.setParameter("snname", snName);
		List<AnomalyDetectionIncident> res =
			query.getResultList();
		em.getTransaction().commit();
		em.close();
		return res;
    }

	@Override
	public void deleteAllIncidents() {
		var em = factory.createEntityManager();
		em.getTransaction().begin();
		em.createQuery("delete from AnomalyDetectionIncident").executeUpdate();
		em.getTransaction().commit();
		em.close();
	}

    @Override
    public void close() throws Exception {
        deleteAllIncidents();
		assert(getIncidents().size() == 0);
		factory.close();
		factory = null;
    }
}
