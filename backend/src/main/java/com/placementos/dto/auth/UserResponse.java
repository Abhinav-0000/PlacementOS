package com.placementos.dto.auth;

import com.placementos.entity.User;

import java.time.Instant;

/**
 * Safe public projection of a User entity. Never exposes password hashes.
 */
public record UserResponse(
        Long id,
        String fullName,
        String email,
        Instant createdAt,
        Instant updatedAt
) {
    public static UserResponse from(User user) {
        return new UserResponse(
                user.getId(),
                user.getFullName(),
                user.getEmail(),
                user.getCreatedAt(),
                user.getUpdatedAt()
        );
    }
}
