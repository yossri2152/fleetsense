package com.fleetsense.fleet_service.workorder;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record WorkOrderRequest(
    @NotBlank @Pattern(regexp = "^[A-Za-z0-9-]{1,20}$") String vehicleId,
    @NotBlank String garage,
    @NotBlank @Pattern(regexp = "LOW|MEDIUM|HIGH") String priority,
    @NotBlank @Size(max = 200) String reason) {
}