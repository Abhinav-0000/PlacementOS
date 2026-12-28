package com.placementos;

import com.placementos.config.JwtProperties;
import com.placementos.security.JwtService;
import com.placementos.security.UserPrincipal;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class JwtServiceTest {

    private static final String VALID_BASE64_SECRET =
            "dGVzdC1vbmx5LXBsYWNlbWVudG9zLWp3dC1zZWNyZXQta2V5LTIwMjYtZm9yLWp1bml0LXRlc3Rz";

    @Test
    void generatesAndValidatesToken() {
        JwtService jwtService = new JwtService(new JwtProperties(VALID_BASE64_SECRET, 900_000L, "placementos-test"));
        UserPrincipal principal = new UserPrincipal(42L, "Ada Lovelace", "ada@example.com", "hashed");

        String token = jwtService.generateToken(principal);

        assertThat(token).isNotBlank();
        assertThat(jwtService.isTokenValid(token)).isTrue();
        assertThat(jwtService.extractEmail(token)).isEqualTo("ada@example.com");
        assertThat(jwtService.getExpirationSeconds()).isEqualTo(900L);
    }

    @Test
    void rejectsTamperedToken() {
        JwtService jwtService = new JwtService(new JwtProperties(VALID_BASE64_SECRET, 900_000L, "placementos-test"));
        UserPrincipal principal = new UserPrincipal(1L, "Ada Lovelace", "ada@example.com", "hashed");

        String token = jwtService.generateToken(principal) + "tampered";

        assertThat(jwtService.isTokenValid(token)).isFalse();
    }

    @Test
    void rejectsExpiredToken() {
        JwtService shortLived = new JwtService(new JwtProperties(VALID_BASE64_SECRET, 1L, "placementos-test"));
        UserPrincipal principal = new UserPrincipal(1L, "Ada Lovelace", "ada@example.com", "hashed");

        String token = shortLived.generateToken(principal);
        try {
            Thread.sleep(20L);
        } catch (InterruptedException ignored) {
            Thread.currentThread().interrupt();
        }

        assertThat(shortLived.isTokenValid(token)).isFalse();
    }

    @Test
    void rejectsWeakOrMissingSecret() {
        assertThatThrownBy(() -> new JwtService(new JwtProperties("", 900_000L, "placementos-test")))
                .isInstanceOf(IllegalStateException.class);

        assertThatThrownBy(() -> new JwtService(new JwtProperties("too-short", 900_000L, "placementos-test")))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void acceptsPlainUtf8SecretWithPunctuation() {
        String plainSecret = "my-plain-random-jwt-secret-with-dashes-and-digits-2026!";
        JwtService jwtService = new JwtService(new JwtProperties(plainSecret, 900_000L, "placementos-test"));
        UserPrincipal principal = new UserPrincipal(7L, "Test User", "test@example.com", "hashed");

        String token = jwtService.generateToken(principal);

        assertThat(jwtService.isTokenValid(token)).isTrue();
        assertThat(jwtService.extractEmail(token)).isEqualTo("test@example.com");
    }

    @Test
    void rejectsTokenWithDifferentIssuer() {
        JwtService issuerA = new JwtService(new JwtProperties(VALID_BASE64_SECRET, 900_000L, "issuer-a"));
        JwtService issuerB = new JwtService(new JwtProperties(VALID_BASE64_SECRET, 900_000L, "issuer-b"));
        UserPrincipal principal = new UserPrincipal(1L, "Ada Lovelace", "ada@example.com", "hashed");

        String token = issuerA.generateToken(principal);

        assertThat(issuerB.isTokenValid(token)).isFalse();
    }
}
