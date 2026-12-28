package com.placementos.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "placementos.jwt")
public record JwtProperties(
        String secret,
        long expirationMs,
        String issuer
) {
}
