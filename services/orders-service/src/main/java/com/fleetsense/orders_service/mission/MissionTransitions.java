package com.fleetsense.orders_service.mission;

import java.util.List;
import java.util.Map;

/** Transitions de statut autorisees pour une livraison. */
public final class MissionTransitions {

    private static final Map<String, List<String>> NEXT = Map.of(
        "CREATED", List.of("PREPARED"),
        "PREPARED", List.of("LOADED"),
        "LOADED", List.of("IN_TRANSIT", "INCIDENT"),
        "IN_TRANSIT", List.of("AT_PORT_BORDER", "DELIVERED", "INCIDENT"),
        "AT_PORT_BORDER", List.of("IN_TRANSIT", "DELIVERED", "INCIDENT"),
        "INCIDENT", List.of("IN_TRANSIT"),
        "DELIVERED", List.of());

    private MissionTransitions() {}

    public static List<String> next(String status) {
        return NEXT.getOrDefault(status, List.of());
    }

    public static boolean allowed(String from, String to) {
        return next(from).contains(to);
    }
}