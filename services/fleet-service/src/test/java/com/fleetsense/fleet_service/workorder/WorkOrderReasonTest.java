package com.fleetsense.fleet_service.workorder;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import java.nio.file.Path;
import java.time.Duration;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.testcontainers.DockerClientFactory;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.wait.strategy.Wait;
import org.testcontainers.utility.MountableFile;

/** Verifie que le motif est enregistre (nettoye) et renvoye. PostgreSQL reel via Testcontainers. */
class WorkOrderReasonTest {

    private static GenericContainer<?> pg;
    private static JdbcTemplate jdbc;
    private static WorkOrderController controller;

    @BeforeAll
    static void start() {
        assumeTrue(DockerClientFactory.instance().isDockerAvailable(), "Docker indisponible : test ignore");
        Path sql = Path.of("..", "..", "data", "sql").toAbsolutePath().normalize();
        pg = new GenericContainer<>("pgvector/pgvector:pg16")
            .withEnv("POSTGRES_USER", "fleetsense")
            .withEnv("POSTGRES_PASSWORD", "it_only_password")
            .withEnv("POSTGRES_DB", "fleetsense")
            .withExposedPorts(5432)
            .withCopyFileToContainer(MountableFile.forHostPath(sql.resolve("000_extensions.sql")),
                "/docker-entrypoint-initdb.d/000_extensions.sql")
            .withCopyFileToContainer(MountableFile.forHostPath(sql.resolve("001_schema.sql")),
                "/docker-entrypoint-initdb.d/001_schema.sql")
            .withCopyFileToContainer(MountableFile.forHostPath(sql.resolve("002_seed.sql")),
                "/docker-entrypoint-initdb.d/002_seed.sql")
            .waitingFor(Wait.forLogMessage(".*database system is ready to accept connections.*\\s", 2))
            .withStartupTimeout(Duration.ofMinutes(3));
        pg.start();
        var ds = new DriverManagerDataSource(
            "jdbc:postgresql://" + pg.getHost() + ":" + pg.getMappedPort(5432) + "/fleetsense",
            "fleetsense", "it_only_password");
        jdbc = new JdbcTemplate(ds);
        controller = new WorkOrderController(jdbc);
    }

    @AfterAll
    static void stop() {
        if (pg != null) pg.stop();
    }

    private static int count() {
        return jdbc.queryForObject("SELECT count(*) FROM work_order", Integer.class);
    }

    @Test
    void reasonIsStoredNormalizedAndListed() {
        var auth = new TestingAuthenticationToken("salma", "n/a");
        var req = new WorkOrderRequest("TN-4521", "Garage Sousse Nord", "HIGH",
            "Surchauffe   moteur\n detectee");
        var res = controller.create(req, auth);

        assertEquals(201, res.getStatusCode().value());
        Object id = res.getBody().get("workOrderId");
        String stored = jdbc.queryForObject(
            "SELECT reason FROM work_order WHERE work_order_id = ?", String.class, id);
        assertEquals("Surchauffe moteur detectee", stored);
        assertTrue(controller.list().stream()
            .anyMatch(m -> "Surchauffe moteur detectee".equals(m.get("reason"))),
            "le motif doit apparaitre dans la liste");
    }

    @Test
    void unknownGarageIsRejectedAndNothingIsStored() {
        int before = count();
        var res = controller.create(
            new WorkOrderRequest("TN-4521", "Garage Pirate", "LOW", "test"),
            new TestingAuthenticationToken("salma", "n/a"));
        assertEquals(400, res.getStatusCode().value());
        assertEquals(before, count());
    }

    @Test
    void unknownVehicleIsRejected() {
        var res = controller.create(
            new WorkOrderRequest("TN-0000", "Garage Sousse Nord", "LOW", "test"),
            new TestingAuthenticationToken("salma", "n/a"));
        assertEquals(404, res.getStatusCode().value());
    }
}