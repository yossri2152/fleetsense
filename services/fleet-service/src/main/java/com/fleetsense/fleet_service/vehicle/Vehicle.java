package com.fleetsense.fleet_service.vehicle;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "vehicle")
public class Vehicle {

    @Id
    @Column(name = "vehicle_id")
    private String vehicleId;

    @Column(name = "truck_type_id", nullable = false)
    private Integer truckTypeId;

    @Column(nullable = false)
    private String model;

    private Integer year;

    @Column(name = "odometer_km", nullable = false)
    private Integer odometerKm;

    @Column(nullable = false)
    private String status;

    protected Vehicle() {}

    public String getVehicleId() { return vehicleId; }
    public Integer getTruckTypeId() { return truckTypeId; }
    public String getModel() { return model; }
    public Integer getYear() { return year; }
    public Integer getOdometerKm() { return odometerKm; }
    public String getStatus() { return status; }
}