package com.fleetsense.telemetry_service.telemetry;

import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class ColdChainController {

    private final JdbcTemplate jdbc;

    public ColdChainController(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @GetMapping("/cold-chain/{shipmentId}")
    public ResponseEntity<Map<String, Object>> get(@PathVariable int shipmentId) {
        List<Map<String, Object>> info = jdbc.queryForList("""
            SELECT s.vehicle_id AS "vehicleId", s.status, o.reference, p.name AS product,
                   p.temp_min AS "tempMin", p.temp_max AS "tempMax",
                   p.max_minutes_out_of_range AS "maxMinutesOut"
            FROM shipment s
            JOIN customer_order o ON o.order_id = s.order_id
            JOIN product_profile p ON p.product_id = o.product_id
            WHERE s.shipment_id = ?""", shipmentId);
        if (info.isEmpty()) return ResponseEntity.notFound().build();

        // Journal + verification de la chaine d'empreintes
        List<Map<String, Object>> events = new ArrayList<>();
        boolean valid = true;
        String prev = "";
        for (Map<String, Object> row : jdbc.queryForList(
                "SELECT id, ts, event_type, temp_c, details, prev_hash, hash FROM cold_chain_log "
                    + "WHERE shipment_id = ? ORDER BY id", shipmentId)) {
            long ts = ((Timestamp) row.get("ts")).getTime();
            String type = (String) row.get("event_type");
            double temp = ((Number) row.get("temp_c")).doubleValue();
            String details = (String) row.get("details");
            String stored = (String) row.get("hash");
            String stPrev = row.get("prev_hash") == null ? "" : (String) row.get("prev_hash");
            if (!stPrev.equals(prev)
                    || !stored.equals(ColdChainService.hash(prev, shipmentId, ts, type, temp, details))) {
                valid = false;
            }
            prev = stored;
            Map<String, Object> e = new LinkedHashMap<>();
            e.put("ts", ((Timestamp) row.get("ts")).toInstant().toString());
            e.put("eventType", type);
            e.put("tempC", temp);
            e.put("details", details);
            events.add(e);
        }

        // Courbe : dernieres mesures de la remorque
        String vehicleId = (String) info.get(0).get("vehicleId");
        List<Map<String, Object>> series = new ArrayList<>(jdbc.queryForList("""
            SELECT ts, trailer_temp_c AS temp FROM telemetry
            WHERE vehicle_id = ? AND trailer_temp_c IS NOT NULL
            ORDER BY ts DESC LIMIT 300""", vehicleId));
        Collections.reverse(series);

        Map<String, Object> out = new LinkedHashMap<>(info.get(0));
        out.put("shipmentId", shipmentId);
        out.put("chainValid", valid);
        out.put("events", events);
        out.put("series", series);
        return ResponseEntity.ok(out);
    }
}