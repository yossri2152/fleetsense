package com.fleetsense.telemetry_service.telemetry;

import java.util.List;
import java.util.Map;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class PositionController {

    private final JdbcTemplate jdbc;

    public PositionController(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    /** Derniere mesure de chaque vehicule. */
    @GetMapping("/positions")
    public List<Map<String, Object>> positions() {
        return jdbc.queryForList("""
            SELECT DISTINCT ON (vehicle_id)
                   vehicle_id AS "vehicleId", lat, lng,
                   speed_kmh AS "speedKmh", engine_temp_c AS "engineTempC",
                   trailer_temp_c AS "trailerTempC", ts
            FROM telemetry
            ORDER BY vehicle_id, ts DESC""");
    }
}