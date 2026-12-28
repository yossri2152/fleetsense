package com.fleetsense.orders_service.mission;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** Conducteur (lecture seule) : user_ref = identifiant Keycloak (sub). */
@Entity
@Table(name = "driver")
public class Driver {

    @Id
    @Column(name = "driver_id")
    private Integer driverId;

    @Column(name = "user_ref")
    private String userRef;

    @Column(name = "full_name", nullable = false)
    private String fullName;

    @Column(name = "phone")
    private String phone;

    protected Driver() {}

    public Integer getDriverId() { return driverId; }
    public String getUserRef() { return userRef; }
    public String getFullName() { return fullName; }
    public String getPhone() { return phone; }
}