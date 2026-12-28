package com.fleetsense.orders_service.mission;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** Client (lecture seule) : seulement les colonnes utiles a une mission. */
@Entity
@Table(name = "customer")
public class Customer {

    @Id
    @Column(name = "customer_id")
    private Integer customerId;

    @Column(name = "name", nullable = false)
    private String name;

    @Column(name = "country")
    private String country;

    @Column(name = "delivery_window")
    private String deliveryWindow;

    protected Customer() {}

    public Integer getCustomerId() { return customerId; }
    public String getName() { return name; }
    public String getCountry() { return country; }
    public String getDeliveryWindow() { return deliveryWindow; }
}