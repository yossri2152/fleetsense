package com.fleetsense.orders_service.mission;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;

/** Vue d'une mission (livraison) pour l'application conducteur. */
public record MissionView(
    Integer shipmentId,
    Integer orderId,
    String orderReference,
    String customerName,
    String customerCountry,
    String deliveryWindow,
    BigDecimal quantityKg,
    OffsetDateTime dueAt,
    String vehicleId,
    String status,
    OffsetDateTime plannedEta,
    OffsetDateTime currentEta,
    Integer delayMinutes,
    String delayCause,
    OffsetDateTime deliveredAt,
    List<String> allowedNextStatuses) {
}