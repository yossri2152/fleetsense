package com.fleetsense.telemetry_service.telemetry;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Suit, par vehicule, la duree passee hors de la plage de temperature. */
public class ColdChainRule {

    public enum Result { NONE, OUT_OF_RANGE, ALERT, BACK_IN_RANGE }

    private record State(long outSince, boolean alerted) {}

    private final Map<String, State> states = new ConcurrentHashMap<>();

    public Result evaluate(String vehicleId, double tempC, double min, double max,
                           long maxOutSeconds, long nowSeconds) {
        boolean out = tempC < min || tempC > max;
        State s = states.get(vehicleId);

        if (!out) {
            if (s != null) {
                states.remove(vehicleId);
                return Result.BACK_IN_RANGE;
            }
            return Result.NONE;
        }
        if (s == null) {
            states.put(vehicleId, new State(nowSeconds, false));
            return Result.OUT_OF_RANGE;
        }
        if (!s.alerted() && nowSeconds - s.outSince() >= maxOutSeconds) {
            states.put(vehicleId, new State(s.outSince(), true));
            return Result.ALERT;
        }
        return Result.NONE;
    }
}