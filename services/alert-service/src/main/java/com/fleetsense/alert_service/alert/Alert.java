package com.fleetsense.alert_service.alert;

import java.time.OffsetDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "alert")
public class Alert {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "alert_id")
    private Integer alertId;

    @Column(name = "vehicle_id")
    private String vehicleId;

    @Column(name = "shipment_id")
    private Integer shipmentId;

    @Column(nullable = false)
    private String type;

    @Column(nullable = false)
    private String severity;

    private String message;

    @Column(nullable = false)
    private String status;

    @Column(name = "created_at", nullable = false)
    private OffsetDateTime createdAt;

    @Column(name = "acked_at")
    private OffsetDateTime ackedAt;

    @Column(name = "acked_by")
    private String ackedBy;

    protected Alert() {}

    public Alert(String vehicleId, String type, String severity, String message) {
        this.vehicleId = vehicleId;
        this.type = type;
        this.severity = severity;
        this.message = message;
        this.status = "OPEN";
        this.createdAt = OffsetDateTime.now();
    }

    public void acknowledge(String user) {
        this.status = "ACKNOWLEDGED";
        this.ackedAt = OffsetDateTime.now();
        this.ackedBy = user;
    }

    public Integer getAlertId() { return alertId; }
    public String getVehicleId() { return vehicleId; }
    public Integer getShipmentId() { return shipmentId; }
    public String getType() { return type; }
    public String getSeverity() { return severity; }
    public String getMessage() { return message; }
    public String getStatus() { return status; }
    public OffsetDateTime getCreatedAt() { return createdAt; }
    public OffsetDateTime getAckedAt() { return ackedAt; }
    public String getAckedBy() { return ackedBy; }
}