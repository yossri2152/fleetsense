package com.fleetsense.fleet_service.workorder;

import java.util.List;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;

@RestController
public class WorkOrderController {

    // Liste fermee, identique a celle du service IA
    static final List<String> GARAGES =
        List.of("Garage Sousse Nord", "Garage Tunis Centre", "Garage Bizerte Port");

    private final JdbcTemplate jdbc;

    public WorkOrderController(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @PostMapping("/work-orders")
    public ResponseEntity<Map<String, Object>> create(@Valid @RequestBody WorkOrderRequest req,
                                                      Authentication auth) {
        if (!GARAGES.contains(req.garage())) {
            return ResponseEntity.badRequest().body(Map.of("error", "Garage non autorise"));
        }
        Integer exists = jdbc.queryForObject(
            "SELECT count(*) FROM vehicle WHERE vehicle_id = ?", Integer.class, req.vehicleId());
        if (exists == null || exists == 0) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("error", "Vehicule inconnu"));
        }
        // Texte libre : une seule ligne, sans retours chariot
        String reason = req.reason().replaceAll("\\s+", " ").trim();

        Integer id = jdbc.queryForObject("""
            INSERT INTO work_order (vehicle_id, garage, priority, created_by, reason)
            VALUES (?, ?, ?, ?, ?) RETURNING work_order_id""",
            Integer.class, req.vehicleId(), req.garage(), req.priority(), "user:" + auth.getName(), reason);

        return ResponseEntity.status(HttpStatus.CREATED).body(Map.of(
            "workOrderId", id, "vehicleId", req.vehicleId(), "garage", req.garage(),
            "priority", req.priority(), "reason", reason, "createdBy", auth.getName()));
    }

    @GetMapping("/work-orders")
    public List<Map<String, Object>> list() {
        return jdbc.queryForList("""
            SELECT work_order_id AS "workOrderId", vehicle_id AS "vehicleId", garage, priority,
                   status, reason, created_by AS "createdBy", created_at AS "createdAt"
            FROM work_order ORDER BY work_order_id DESC LIMIT 50""");
    }
}