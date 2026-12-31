package com.fleetsense.orders_service.order;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import com.fleetsense.orders_service.mission.MissionTransitions;

import jakarta.validation.Valid;

@RestController
@RequestMapping
public class OrderController {

    private final OrderRepository orders;
    private final ShipmentRepository shipments;

    public OrderController(OrderRepository orders, ShipmentRepository shipments) {
        this.orders = orders;
        this.shipments = shipments;
    }

    @GetMapping("/orders")
    public List<CustomerOrder> listOrders() {
        return orders.findAll();
    }

    @GetMapping("/orders/{id}")
    public ResponseEntity<CustomerOrder> getOrder(@PathVariable Integer id) {
        return orders.findById(id).map(ResponseEntity::ok)
            .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/orders/{id}/shipments")
    public List<Shipment> orderShipments(@PathVariable Integer id) {
        return shipments.findByOrderId(id);
    }

    @GetMapping("/shipments")
    public List<Shipment> listShipments() {
        return shipments.findAll();
    }

    @GetMapping("/shipments/{id}")
    public ResponseEntity<Shipment> getShipment(@PathVariable Integer id) {
        return shipments.findById(id).map(ResponseEntity::ok)
            .orElse(ResponseEntity.notFound().build());
    }

    @PatchMapping("/shipments/{id}/status")
    @Transactional
    public Shipment updateStatus(@PathVariable Integer id, @Valid @RequestBody StatusUpdate body) {
        Shipment s = shipments.findById(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Livraison introuvable"));
        if (!MissionTransitions.allowed(s.getStatus(), body.status())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                "Transition interdite : " + s.getStatus() + " -> " + body.status());
        }
        s.setStatus(body.status());
        return s;
    }
}