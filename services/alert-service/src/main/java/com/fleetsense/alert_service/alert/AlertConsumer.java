package com.fleetsense.alert_service.alert;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

@Component
public class AlertConsumer {

    private static final Logger log = LoggerFactory.getLogger(AlertConsumer.class);

    private final ObjectMapper mapper = new ObjectMapper();
    private final AlertRepository repo;

    public AlertConsumer(AlertRepository repo) {
        this.repo = repo;
    }

    @KafkaListener(topics = "alerts.created")
    public void onMessage(String payload) {
        try {
            JsonNode n = mapper.readTree(payload);
            Alert a = new Alert(
                n.path("vehicleId").asString(null),
                n.path("type").asString("UNKNOWN"),
                n.path("severity").asString("WARNING"),
                n.path("message").asString(null));
            repo.save(a);
            log.info("Alerte enregistree: {} {} {}", a.getVehicleId(), a.getType(), a.getSeverity());
        } catch (Exception e) {
            log.warn("Alerte illisible ignoree: {}", e.getMessage());
        }
    }
}