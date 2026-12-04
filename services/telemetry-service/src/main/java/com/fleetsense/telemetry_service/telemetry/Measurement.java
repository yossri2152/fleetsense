package com.fleetsense.telemetry_service.telemetry;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record Measurement(
    String vehicleId,
    String timestamp,
    Double lat,
    Double lng,
    Double speedKmh,
    Double engineTempC,
    Double fuelPct,
    Double trailerTempC,
    Double setpointC,
    Double humidityPct,
    Boolean doorOpen,
    String reeferStatus) {
}