package com.fleetsense.orders_service.order;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record StatusUpdate(
    @NotBlank
    @Pattern(regexp = "CREATED|PREPARED|LOADED|IN_TRANSIT|AT_PORT_BORDER|DELIVERED|INCIDENT")
    String status) {
}