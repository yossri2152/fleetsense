package com.fleetsense.orders_service.order;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

public interface ShipmentRepository extends JpaRepository<Shipment, Integer> {
    List<Shipment> findByOrderId(Integer orderId);
    List<Shipment> findByDriverIdOrderByPlannedEtaAsc(Integer driverId);
}