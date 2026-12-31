package com.fleetsense.orders_service.mission;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assumptions.assumeTrue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.file.Path;
import java.time.Duration;
import java.util.UUID;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.testcontainers.DockerClientFactory;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.wait.strategy.Wait;
import org.testcontainers.utility.MountableFile;

/**
 * Test d'integration de l'API missions : PostgreSQL reel (Testcontainers, scripts data/sql)
 * et faux jetons JWT (aucun Keycloak). Ignore automatiquement si Docker n'est pas disponible.
 */
@SpringBootTest(properties = {
    "spring.security.oauth2.resourceserver.jwt.jwk-set-uri=http://localhost:1/jwks"
})
@AutoConfigureMockMvc
class MissionIntegrationTest {

    private static GenericContainer<?> pg;

    @BeforeAll
    static void startDb() {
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
    }

    @AfterAll
    static void stopDb() {
        if (pg != null) pg.stop();
    }

    @DynamicPropertySource
    static void props(DynamicPropertyRegistry r) {
        r.add("spring.datasource.url",
            () -> "jdbc:postgresql://" + pg.getHost() + ":" + pg.getMappedPort(5432) + "/fleetsense");
        r.add("spring.datasource.username", () -> "fleetsense");
        r.add("spring.datasource.password", () -> "it_only_password");
    }

    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;

    // ---------- outils ----------

    private static RequestPostProcessor as(String subject, String role) {
        return jwt().jwt(j -> j.subject(subject)).authorities(new SimpleGrantedAuthority("ROLE_" + role));
    }

    private static String newSub() {
        return "it-" + UUID.randomUUID();
    }

    private int newDriver(String sub, String name) {
        return jdbc.queryForObject(
            "INSERT INTO driver (user_ref, full_name) VALUES (?, ?) RETURNING driver_id",
            Integer.class, sub, name);
    }

    private int newShipment(Integer driverId, String vehicle, String status) {
        Integer customer = jdbc.queryForObject(
            "INSERT INTO customer (name, country) VALUES ('Client test', 'FR') RETURNING customer_id", Integer.class);
        Integer productId = jdbc.queryForObject(
            "SELECT product_id FROM product_profile WHERE name = 'Tomates'", Integer.class);
        String ref = "IT-" + UUID.randomUUID().toString().substring(0, 8);
        Integer order = jdbc.queryForObject("""
            INSERT INTO customer_order (reference, customer_id, product_id, quantity_kg, due_at)
            VALUES (?, ?, ?, 1000, now() + interval '1 day') RETURNING order_id""",
            Integer.class, ref, customer, productId);
        return jdbc.queryForObject("""
            INSERT INTO shipment (order_id, vehicle_id, driver_id, status)
            VALUES (?, ?, ?, ?) RETURNING shipment_id""",
            Integer.class, order, vehicle, driverId, status);
    }

    private String dbStatus(int shipmentId) {
        return jdbc.queryForObject("SELECT status FROM shipment WHERE shipment_id = ?", String.class, shipmentId);
    }

    private static String body(String target) {
        return "{\"status\":\"" + target + "\"}";
    }

    // ---------- tests ----------

    @Test
    void withoutTokenIs401() throws Exception {
        mvc.perform(get("/missions")).andExpect(status().isUnauthorized());
    }

    @Test
    void driverSeesOnlyOwnActiveMissions() throws Exception {
        String subA = newSub();
        int a = newDriver(subA, "Conducteur A");
        int b = newDriver(newSub(), "Conducteur B");
        int mine = newShipment(a, "TN-4521", "IN_TRANSIT");
        newShipment(a, "TN-4521", "DELIVERED");
        newShipment(b, "TN-3307", "IN_TRANSIT");

        mvc.perform(get("/missions").with(as(subA, "DRIVER")))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.length()").value(1))
            .andExpect(jsonPath("$[0].shipmentId").value(mine))
            .andExpect(jsonPath("$[0].status").value("IN_TRANSIT"));
    }

    @Test
    void includeDeliveredShowsHistory() throws Exception {
        String sub = newSub();
        int d = newDriver(sub, "Conducteur H");
        newShipment(d, "TN-4521", "IN_TRANSIT");
        newShipment(d, "TN-4521", "DELIVERED");

        mvc.perform(get("/missions").param("includeDelivered", "true").with(as(sub, "DRIVER")))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.length()").value(2));
    }

    @Test
    void otherDriversMissionIs404ForDetailAndStatus() throws Exception {
        String subA = newSub();
        newDriver(subA, "Conducteur A2");
        int b = newDriver(newSub(), "Conducteur B2");
        int theirs = newShipment(b, "TN-3307", "IN_TRANSIT");

        mvc.perform(get("/missions/" + theirs).with(as(subA, "DRIVER")))
            .andExpect(status().isNotFound());
        mvc.perform(patch("/missions/" + theirs + "/status").with(as(subA, "DRIVER"))
                .contentType(MediaType.APPLICATION_JSON).content(body("AT_PORT_BORDER")))
            .andExpect(status().isNotFound());
        assertEquals("IN_TRANSIT", dbStatus(theirs), "la mission d'un autre ne doit pas changer");
    }

    @Test
    void ownMissionDetailIs200WithAllowedNextStatuses() throws Exception {
        String sub = newSub();
        int d = newDriver(sub, "Conducteur D");
        int s = newShipment(d, "TN-4521", "IN_TRANSIT");

        mvc.perform(get("/missions/" + s).with(as(sub, "DRIVER")))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.shipmentId").value(s))
            .andExpect(jsonPath("$.vehicleId").value("TN-4521"))
            .andExpect(jsonPath("$.allowedNextStatuses.length()").value(3));
    }

    @Test
    void invalidTransitionIs409AndStatusUnchanged() throws Exception {
        String sub = newSub();
        int d = newDriver(sub, "Conducteur T");
        int s = newShipment(d, "TN-4521", "IN_TRANSIT");

        mvc.perform(patch("/missions/" + s + "/status").with(as(sub, "DRIVER"))
                .contentType(MediaType.APPLICATION_JSON).content(body("PREPARED")))
            .andExpect(status().isConflict());
        assertEquals("IN_TRANSIT", dbStatus(s));
    }

    @Test
    void validTransitionIs200AndPersisted() throws Exception {
        String sub = newSub();
        int d = newDriver(sub, "Conducteur V");
        int s = newShipment(d, "TN-4521", "IN_TRANSIT");

        mvc.perform(patch("/missions/" + s + "/status").with(as(sub, "DRIVER"))
                .contentType(MediaType.APPLICATION_JSON).content(body("AT_PORT_BORDER")))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("AT_PORT_BORDER"));
        assertEquals("AT_PORT_BORDER", dbStatus(s));
    }

    @Test
    void driverCannotUseManagerEndpoints() throws Exception {
        String sub = newSub();
        int d = newDriver(sub, "Conducteur M");
        int s = newShipment(d, "TN-4521", "IN_TRANSIT");

        mvc.perform(get("/shipments").with(as(sub, "DRIVER"))).andExpect(status().isForbidden());
        mvc.perform(get("/orders").with(as(sub, "DRIVER"))).andExpect(status().isForbidden());
        mvc.perform(patch("/shipments/" + s + "/status").with(as(sub, "DRIVER"))
                .contentType(MediaType.APPLICATION_JSON).content(body("DELIVERED")))
            .andExpect(status().isForbidden());
        assertEquals("IN_TRANSIT", dbStatus(s));
    }

    @Test
    void managerSeesAllMissions() throws Exception {
        int d = newDriver(newSub(), "Conducteur X");
        int s = newShipment(d, "TN-3307", "IN_TRANSIT");

        mvc.perform(get("/missions").with(as(newSub(), "MANAGER")))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[?(@.shipmentId == " + s + ")]").isNotEmpty());
    }

    @Test
    void unlinkedDriverGetsEmptyList() throws Exception {
        mvc.perform(get("/missions").with(as(newSub(), "DRIVER")))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void salesCannotUseMissions() throws Exception {
        mvc.perform(get("/missions").with(as(newSub(), "SALES"))).andExpect(status().isForbidden());
    }

    @Test
    void managerInvalidTransitionIs409() throws Exception {
        int d = newDriver(newSub(), "Conducteur P1");
        int s = newShipment(d, "TN-4521", "DELIVERED");

        mvc.perform(patch("/shipments/" + s + "/status").with(as(newSub(), "MANAGER"))
                .contentType(MediaType.APPLICATION_JSON).content(body("IN_TRANSIT")))
            .andExpect(status().isConflict());
        assertEquals("DELIVERED", dbStatus(s));
    }

    @Test
    void managerValidTransitionIs200() throws Exception {
        int d = newDriver(newSub(), "Conducteur P2");
        int s = newShipment(d, "TN-4521", "LOADED");

        mvc.perform(patch("/shipments/" + s + "/status").with(as(newSub(), "MANAGER"))
                .contentType(MediaType.APPLICATION_JSON).content(body("IN_TRANSIT")))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("IN_TRANSIT"));
        assertEquals("IN_TRANSIT", dbStatus(s));
    }

    @Test
    void managerUnknownShipmentIs404() throws Exception {
        mvc.perform(patch("/shipments/999999/status").with(as(newSub(), "MANAGER"))
                .contentType(MediaType.APPLICATION_JSON).content(body("PREPARED")))
            .andExpect(status().isNotFound());
    }

    @Test
    void managerUnknownStatusValueIs400() throws Exception {
        int d = newDriver(newSub(), "Conducteur P3");
        int s = newShipment(d, "TN-4521", "IN_TRANSIT");

        mvc.perform(patch("/shipments/" + s + "/status").with(as(newSub(), "MANAGER"))
                .contentType(MediaType.APPLICATION_JSON).content(body("FOO")))
            .andExpect(status().isBadRequest());
        assertEquals("IN_TRANSIT", dbStatus(s));
    }}
