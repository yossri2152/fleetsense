package com.fleetsense.alert_service.alert;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/alerts")
public class AlertController {

    private final AlertRepository repo;

    public AlertController(AlertRepository repo) {
        this.repo = repo;
    }

    @GetMapping
    public List<Alert> list(@RequestParam(required = false) String status,
                            @RequestParam(required = false) String severity) {
        if (status != null) return repo.findByStatusOrderByCreatedAtDesc(status);
        if (severity != null) return repo.findBySeverityOrderByCreatedAtDesc(severity);
        return repo.findAllByOrderByCreatedAtDesc();
    }

    @PostMapping("/{id}/ack")
    @Transactional
    public ResponseEntity<Alert> ack(@PathVariable Integer id, Authentication auth) {
        return repo.findById(id).map(a -> {
            a.acknowledge(auth.getName());
            return ResponseEntity.ok(a);
        }).orElse(ResponseEntity.notFound().build());
    }
}