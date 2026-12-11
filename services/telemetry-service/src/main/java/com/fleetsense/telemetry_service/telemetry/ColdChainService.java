package com.fleetsense.telemetry_service.telemetry;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

@Component
public class ColdChainService {

    private static final Logger log = LoggerFactory.getLogger(ColdChainService.class);

    private final ColdChainRule rule = new ColdChainRule();
    private final JdbcTemplate jdbc;
    private final KafkaTemplate<String, String> kafka;
    private final long demoMaxSeconds;

    public ColdChainService(JdbcTemplate jdbc, KafkaTemplate<String, String> kafka,
                            @Value("${fleetsense.coldchain.demo-max-seconds:0}") long demoMaxSeconds) {
        this.jdbc = jdbc;
        this.kafka = kafka;
        this.demoMaxSeconds = demoMaxSeconds;
    }

    public void process(Measurement m) {
        if (m.trailerTempC() == null) return;

        List<Map<String, Object>> rows = jdbc.queryForList("""
            SELECT s.shipment_id, p.temp_min, p.temp_max, p.max_minutes_out_of_range
            FROM shipment s
            JOIN customer_order o ON o.order_id = s.order_id
            JOIN product_profile p ON p.product_id = o.product_id
            WHERE s.vehicle_id = ? AND s.status <> 'DELIVERED'
            ORDER BY s.shipment_id DESC LIMIT 1""", m.vehicleId());
        if (rows.isEmpty()) return;

        Map<String, Object> r = rows.get(0);
        int shipmentId = ((Number) r.get("shipment_id")).intValue();
        double min = ((Number) r.get("temp_min")).doubleValue();
        double max = ((Number) r.get("temp_max")).doubleValue();
        long maxOut = demoMaxSeconds > 0
            ? demoMaxSeconds
            : ((Number) r.get("max_minutes_out_of_range")).longValue() * 60;
        double temp = m.trailerTempC();

        switch (rule.evaluate(m.vehicleId(), temp, min, max, maxOut, Instant.now().getEpochSecond())) {
            case OUT_OF_RANGE -> logEvent(shipmentId, "OUT_OF_RANGE", temp,
                String.format(Locale.ROOT, "Hors plage [%.1f ; %.1f]", min, max));
            case BACK_IN_RANGE -> logEvent(shipmentId, "BACK_IN_RANGE", temp, "Retour dans la plage");
            case ALERT -> {
                logEvent(shipmentId, "COLD_DRIFT_ALERT", temp,
                    "Duree hors plage depassee (" + maxOut + " s)");
                String alert = String.format(Locale.ROOT,
                    "{\"vehicleId\":\"%s\",\"shipmentId\":%d,\"type\":\"COLD_DRIFT\",\"severity\":\"CRITICAL\","
                        + "\"value\":%.1f,\"message\":\"Derive de temperature remorque (%.1f C, plage %.1f a %.1f)\"}",
                    m.vehicleId(), shipmentId, temp, temp, min, max);
                kafka.send("alerts.created", m.vehicleId(), alert);
                log.info("ALERTE froid {} expedition {} a {} C", m.vehicleId(), shipmentId, temp);
            }
            case NONE -> { }
        }
    }

    private void logEvent(int shipmentId, String type, double temp, String details) {
        String prev = jdbc.query(
            "SELECT hash FROM cold_chain_log WHERE shipment_id = ? ORDER BY id DESC LIMIT 1",
            rs -> rs.next() ? rs.getString(1) : "", shipmentId);
        long ts = System.currentTimeMillis();
        String hash = hash(prev, shipmentId, ts, type, temp, details);
        jdbc.update("""
            INSERT INTO cold_chain_log (shipment_id, ts, event_type, temp_c, details, prev_hash, hash)
            VALUES (?, ?, ?, ?, ?, ?, ?)""",
            shipmentId, Timestamp.from(Instant.ofEpochMilli(ts)), type, temp, details, prev, hash);
    }

    /** Empreinte chainee : toute modification d'une ligne casse la chaine. */
    public static String hash(String prev, int shipmentId, long tsMillis, String type,
                              double temp, String details) {
        String data = String.join("|", prev == null ? "" : prev, String.valueOf(shipmentId),
            String.valueOf(tsMillis), type, String.format(Locale.ROOT, "%.1f", temp), details);
        try {
            byte[] d = MessageDigest.getInstance("SHA-256").digest(data.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte b : d) sb.append(String.format("%02x", b));
            return sb.toString();
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }
}