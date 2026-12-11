package com.fleetsense.telemetry_service.telemetry;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

import tools.jackson.databind.ObjectMapper;

@Component
public class TelemetryConsumer {

    private static final Logger log = LoggerFactory.getLogger(TelemetryConsumer.class);

    private final ObjectMapper mapper = new ObjectMapper();
    private final OverheatRule overheat = new OverheatRule(105.0, 3);
    private final JdbcTemplate jdbc;
    private final KafkaTemplate<String, String> kafka;
    private final ColdChainService coldChain;

    public TelemetryConsumer(JdbcTemplate jdbc, KafkaTemplate<String, String> kafka,
                             ColdChainService coldChain) {
        this.jdbc = jdbc;
        this.kafka = kafka;
        this.coldChain = coldChain;
    }

    @KafkaListener(topics = "telemetry.raw")
    public void onMessage(String payload) {
        Measurement m;
        try {
            m = mapper.readValue(payload, Measurement.class);
        } catch (Exception e) {
            log.warn("Message invalide -> telemetry.dlq: {}", e.getMessage());
            kafka.send("telemetry.dlq", payload);
            return;
        }
        if (m.vehicleId() == null || m.engineTempC() == null) {
            kafka.send("telemetry.dlq", payload);
            return;
        }

        try {
            jdbc.update("""
                INSERT INTO telemetry (vehicle_id, ts, lat, lng, speed_kmh, engine_temp_c, fuel_pct,
                                       trailer_temp_c, setpoint_c, humidity_pct, door_open, reefer_status)
                VALUES (?, now(), ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)""",
                m.vehicleId(), m.lat(), m.lng(), m.speedKmh(), m.engineTempC(), m.fuelPct(),
                m.trailerTempC(), m.setpointC(), m.humidityPct(), m.doorOpen(), m.reeferStatus());
        } catch (Exception e) {
            log.warn("Insertion impossible pour {}: {}", m.vehicleId(), e.getMessage());
            kafka.send("telemetry.dlq", payload);
            return;
        }

        overheat.evaluate(m.vehicleId(), m.engineTempC()).ifPresent(temp -> {
            String alert = String.format(java.util.Locale.ROOT,
                "{\"vehicleId\":\"%s\",\"type\":\"OVERHEAT\",\"severity\":\"CRITICAL\",\"value\":%.1f,\"message\":\"Surchauffe moteur\"}",
                m.vehicleId(), temp);
            kafka.send("alerts.created", m.vehicleId(), alert);
            log.info("ALERTE surchauffe {} a {} C", m.vehicleId(), temp);
        });

        try {
            coldChain.process(m);
        } catch (Exception e) {
            log.warn("Chaine du froid: erreur pour {}: {}", m.vehicleId(), e.getMessage());
        }
    }
}