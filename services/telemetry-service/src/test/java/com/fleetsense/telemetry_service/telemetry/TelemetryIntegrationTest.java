package com.fleetsense.telemetry_service.telemetry;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.consumer.KafkaConsumer;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.test.context.EmbeddedKafka;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.DockerClientFactory;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.wait.strategy.Wait;
import org.testcontainers.utility.MountableFile;

/**
 * Test d'integration : PostgreSQL reel (Testcontainers, scripts data/sql) + Kafka embarque.
 * Ignore automatiquement si Docker n'est pas disponible.
 */
@SpringBootTest(
    webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
    properties = {
        "fleetsense.coldchain.demo-max-seconds=2",
        "spring.kafka.consumer.auto-offset-reset=earliest",
        "spring.security.oauth2.resourceserver.jwt.jwk-set-uri=http://localhost:1/jwks"
    })
@EmbeddedKafka(partitions = 1,
    topics = {"telemetry.raw", "alerts.created", "telemetry.dlq"},
    bootstrapServersProperty = "spring.kafka.bootstrap-servers")
class TelemetryIntegrationTest {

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

    @Autowired JdbcTemplate jdbc;
    @Autowired KafkaTemplate<String, String> kafka;
    @Value("${spring.kafka.bootstrap-servers}") String bootstrap;
    @Value("${local.server.port}") int port;

    private KafkaConsumer<String, String> consumer(String topic) {
        var c = new KafkaConsumer<String, String>(Map.<String, Object>of(
            ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, bootstrap,
            ConsumerConfig.GROUP_ID_CONFIG, "it-" + UUID.randomUUID(),
            ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest",
            ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class,
            ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class));
        c.subscribe(List.of(topic));
        return c;
    }

    private static List<String> poll(KafkaConsumer<String, String> c, long ms) {
        List<String> out = new ArrayList<>();
        c.poll(Duration.ofMillis(ms)).forEach(r -> out.add(r.value()));
        return out;
    }

    private static String measurement(String vehicle, double trailerTemp) {
        return String.format(java.util.Locale.ROOT,
            "{\"vehicleId\":\"%s\",\"timestamp\":\"2026-01-01T00:00:00Z\",\"lat\":36.8,\"lng\":10.1,"
                + "\"speedKmh\":60.0,\"engineTempC\":80.0,\"fuelPct\":50.0,\"trailerTempC\":%.1f,"
                + "\"setpointC\":4.0,\"humidityPct\":85.0,\"doorOpen\":false,\"reeferStatus\":\"RUNNING\"}",
            vehicle, trailerTemp);
    }

    private int createShipment(String vehicle, String product, String reference) {
        Integer customer = jdbc.queryForObject(
            "INSERT INTO customer (name) VALUES ('Client test') RETURNING customer_id", Integer.class);
        Integer productId = jdbc.queryForObject(
            "SELECT product_id FROM product_profile WHERE name = ?", Integer.class, product);
        Integer order = jdbc.queryForObject("""
            INSERT INTO customer_order (reference, customer_id, product_id, quantity_kg, due_at)
            VALUES (?, ?, ?, 1000, now() + interval '1 day') RETURNING order_id""",
            Integer.class, reference, customer, productId);
        return jdbc.queryForObject("""
            INSERT INTO shipment (order_id, vehicle_id, status)
            VALUES (?, ?, 'IN_TRANSIT') RETURNING shipment_id""", Integer.class, order, vehicle);
    }

    @Test
    void coldDriftProducesAlertAndTamperEvidentLog() {
        int shipmentId = createShipment("TN-4521", "Tomates", "CMD-IT-1");
        boolean found = false;
        try (var alerts = consumer("alerts.created")) {
            for (int i = 0; i < 25 && !found; i++) {
                kafka.send("telemetry.raw", "TN-4521", measurement("TN-4521", 12.0));
                for (String v : poll(alerts, 1000)) {
                    if (v.contains("COLD_DRIFT") && v.contains("\"shipmentId\":" + shipmentId)) found = true;
                }
            }
        }
        assertTrue(found, "alerte COLD_DRIFT attendue sur alerts.created");

        List<Map<String, Object>> rows = jdbc.queryForList(
            "SELECT event_type, prev_hash, hash FROM cold_chain_log WHERE shipment_id = ? ORDER BY id", shipmentId);
        List<Object> types = rows.stream().map(r -> r.get("event_type")).toList();
        assertTrue(types.contains("OUT_OF_RANGE"), "evenement OUT_OF_RANGE attendu : " + types);
        assertTrue(types.contains("COLD_DRIFT_ALERT"), "evenement COLD_DRIFT_ALERT attendu : " + types);

        String previous = "";
        for (Map<String, Object> r : rows) {
            assertEquals(previous, r.get("prev_hash"), "chaine d'empreintes rompue");
            previous = (String) r.get("hash");
        }
        Integer n = jdbc.queryForObject(
            "SELECT count(*) FROM telemetry WHERE vehicle_id = 'TN-4521'", Integer.class);
        assertTrue(n != null && n > 0, "releves enregistres dans telemetry");
    }

    @Test
    void invalidMessageGoesToDeadLetterTopic() {
        String bad = "ceci n'est pas du json " + UUID.randomUUID();
        boolean found = false;
        try (var dlq = consumer("telemetry.dlq")) {
            kafka.send("telemetry.raw", "X", bad);
            for (int i = 0; i < 15 && !found; i++) {
                if (poll(dlq, 1000).contains(bad)) found = true;
            }
        }
        assertTrue(found, "message invalide attendu sur telemetry.dlq");
    }

    @Test
    void positionsRequireAuthentication() throws Exception {
        var http = HttpClient.newHttpClient();
        String base = "http://localhost:" + port;

        var noToken = http.send(HttpRequest.newBuilder(URI.create(base + "/positions")).GET().build(),
            HttpResponse.BodyHandlers.discarding());
        assertEquals(401, noToken.statusCode(), "sans jeton : 401");

        var fakeToken = http.send(HttpRequest.newBuilder(URI.create(base + "/positions"))
            .header("Authorization", "Bearer abc.def.ghi").GET().build(), HttpResponse.BodyHandlers.discarding());
        assertEquals(401, fakeToken.statusCode(), "faux jeton : 401");

        var health = http.send(HttpRequest.newBuilder(URI.create(base + "/actuator/health")).GET().build(),
            HttpResponse.BodyHandlers.discarding());
        assertEquals(200, health.statusCode(), "health reste ouvert");
    }
}