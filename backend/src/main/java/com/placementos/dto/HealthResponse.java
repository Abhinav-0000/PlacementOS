package com.placementos.dto;

import java.time.Instant;

public record HealthResponse(
        String status,
        String service,
        String timestamp
) {
    public static HealthResponse up(String service) {
        return new HealthResponse("UP", service, Instant.now().toString());
    }
}
