package com.fleetsense.orders_service.order;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "customer_order")
public class CustomerOrder {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "order_id")
    private Integer orderId;

    @Column(nullable = false)
    private String reference;

    @Column(name = "customer_id", nullable = false)
    private Integer customerId;

    @Column(name = "product_id", nullable = false)
    private Integer productId;

    @Column(name = "quantity_kg", nullable = false)
    private BigDecimal quantityKg;

    @Column(name = "due_at", nullable = false)
    private OffsetDateTime dueAt;

    @Column(name = "created_at", nullable = false)
    private OffsetDateTime createdAt;

    protected CustomerOrder() {}

    public Integer getOrderId() { return orderId; }
    public String getReference() { return reference; }
    public Integer getCustomerId() { return customerId; }
    public Integer getProductId() { return productId; }
    public BigDecimal getQuantityKg() { return quantityKg; }
    public OffsetDateTime getDueAt() { return dueAt; }
    public OffsetDateTime getCreatedAt() { return createdAt; }
}