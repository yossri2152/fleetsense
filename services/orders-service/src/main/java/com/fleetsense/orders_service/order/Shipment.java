package com.fleetsense.orders_service.order;

import java.time.OffsetDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "shipment")
public class Shipment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "shipment_id")
    private Integer shipmentId;

    @Column(name = "order_id", nullable = false)
    private Integer orderId;

    @Column(name = "vehicle_id", nullable = false)
    private String vehicleId;

    @Column(name = "driver_id")
    private Integer driverId;

    @Column(nullable = false)
    private String status;

    @Column(name = "planned_eta")
    private OffsetDateTime plannedEta;

    @Column(name = "current_eta")
    private OffsetDateTime currentEta;

    @Column(name = "delay_minutes", nullable = false)
    private Integer delayMinutes;

    @Column(name = "delay_cause")
    private String delayCause;

    @Column(name = "delivered_at")
    private OffsetDateTime deliveredAt;

    @Column(name = "created_at", nullable = false)
    private OffsetDateTime createdAt;

    protected Shipment() {}

    public Integer getShipmentId() { return shipmentId; }
    public Integer getOrderId() { return orderId; }
    public String getVehicleId() { return vehicleId; }
    public Integer getDriverId() { return driverId; }
    public String getStatus() { return status; }
    public OffsetDateTime getPlannedEta() { return plannedEta; }
    public OffsetDateTime getCurrentEta() { return currentEta; }
    public Integer getDelayMinutes() { return delayMinutes; }
    public String getDelayCause() { return delayCause; }
    public OffsetDateTime getDeliveredAt() { return deliveredAt; }
    public OffsetDateTime getCreatedAt() { return createdAt; }

    public void setStatus(String status) {
        this.status = status;
        if ("DELIVERED".equals(status)) {
            this.deliveredAt = OffsetDateTime.now();
        }
    }
}