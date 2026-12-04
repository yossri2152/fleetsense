package com.fleetsense.telemetry_service.telemetry;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/** Alerte quand la temperature moteur depasse le seuil sur N mesures consecutives. */
public class OverheatRule {

    private final double threshold;
    private final int consecutive;
    private final Map<String, Integer> counters = new ConcurrentHashMap<>();

    public OverheatRule(double threshold, int consecutive) {
        this.threshold = threshold;
        this.consecutive = consecutive;
    }

    /** Retourne la temperature declenchante, une seule fois par episode. */
    public Optional<Double> evaluate(String vehicleId, double engineTempC) {
        if (engineTempC <= threshold) {
            counters.put(vehicleId, 0);
            return Optional.empty();
        }
        int n = counters.merge(vehicleId, 1, Integer::sum);
        return n == consecutive ? Optional.of(engineTempC) : Optional.empty();
    }
}