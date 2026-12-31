package com.placementos.dto.career;

import jakarta.validation.constraints.Positive;

/**
 * Request body for creating a readiness snapshot for a specific career role.
 * When omitted, the authenticated user's configured target role is used.
 */
public record CreateReadinessSnapshotRequest(
        @Positive(message = "Career role ID must be positive")
        Long roleId
) {
}
