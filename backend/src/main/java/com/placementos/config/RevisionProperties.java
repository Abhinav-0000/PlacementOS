package com.placementos.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.ZoneId;

@ConfigurationProperties(prefix = "placementos.revision")
public record RevisionProperties(
        String defaultTimezone
) {
    public ZoneId resolveDefaultZoneId() {
        String tz = (defaultTimezone == null || defaultTimezone.isBlank())
                ? "Asia/Kolkata"
                : defaultTimezone.trim();
        return ZoneId.of(tz);
    }
}
