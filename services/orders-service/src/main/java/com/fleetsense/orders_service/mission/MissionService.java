package com.fleetsense.orders_service.mission;

import java.util.List;

import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.fleetsense.orders_service.order.CustomerOrder;
import com.fleetsense.orders_service.order.OrderRepository;
import com.fleetsense.orders_service.order.Shipment;
import com.fleetsense.orders_service.order.ShipmentRepository;

@Service
public class MissionService {

    private final ShipmentRepository shipments;
    private final OrderRepository orders;
    private final CustomerRepository customers;
    private final DriverRepository drivers;

    public MissionService(ShipmentRepository shipments, OrderRepository orders,
                          CustomerRepository customers, DriverRepository drivers) {
        this.shipments = shipments;
        this.orders = orders;
        this.customers = customers;
        this.drivers = drivers;
    }

    /** Conducteur : ses missions. Manager/admin : toutes. */
    @Transactional(readOnly = true)
    public List<MissionView> list(String subject, boolean staff, boolean includeDelivered) {
        List<Shipment> found;
        if (staff) {
            found = shipments.findAll(Sort.by("plannedEta"));
        } else {
            var driver = drivers.findByUserRef(subject);
            if (driver.isEmpty()) {
                return List.of();
            }
            found = shipments.findByDriverIdOrderByPlannedEtaAsc(driver.get().getDriverId());
        }
        return found.stream()
            .filter(s -> includeDelivered || !"DELIVERED".equals(s.getStatus()))
            .map(this::toView)
            .toList();
    }

    @Transactional(readOnly = true)
    public MissionView get(Integer id, String subject, boolean staff) {
        return toView(load(id, subject, staff));
    }

    @Transactional
    public MissionView updateStatus(Integer id, String target, String subject, boolean staff) {
        Shipment s = load(id, subject, staff);
        if (!MissionTransitions.allowed(s.getStatus(), target)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                "Transition interdite : " + s.getStatus() + " -> " + target);
        }
        s.setStatus(target);
        return toView(s);
    }

    /** Une mission d'un autre conducteur est traitee comme inexistante (404). */
    private Shipment load(Integer id, String subject, boolean staff) {
        Shipment s = shipments.findById(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Mission introuvable"));
        if (!staff && !ownedBy(s, subject)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Mission introuvable");
        }
        return s;
    }

    private boolean ownedBy(Shipment s, String subject) {
        if (s.getDriverId() == null || subject == null) {
            return false;
        }
        return drivers.findByUserRef(subject)
            .map(d -> d.getDriverId().equals(s.getDriverId()))
            .orElse(false);
    }

    private MissionView toView(Shipment s) {
        CustomerOrder o = orders.findById(s.getOrderId()).orElse(null);
        Customer c = (o == null) ? null : customers.findById(o.getCustomerId()).orElse(null);
        return new MissionView(
            s.getShipmentId(),
            s.getOrderId(),
            o == null ? null : o.getReference(),
            c == null ? null : c.getName(),
            c == null ? null : c.getCountry(),
            c == null ? null : c.getDeliveryWindow(),
            o == null ? null : o.getQuantityKg(),
            o == null ? null : o.getDueAt(),
            s.getVehicleId(),
            s.getStatus(),
            s.getPlannedEta(),
            s.getCurrentEta(),
            s.getDelayMinutes(),
            s.getDelayCause(),
            s.getDeliveredAt(),
            MissionTransitions.next(s.getStatus()));
    }
}