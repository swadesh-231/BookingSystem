package com.security.jwt;

import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.MACSigner;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.PlainJWT;
import com.nimbusds.jwt.SignedJWT;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.oauth2.jwt.JwtException;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

class JwtServiceTests {

    private static final Instant NOW = Instant.parse("2026-12-23T10:00:00Z");
    private static final JwtProperties PROPERTIES = new JwtProperties(
            "access-secret-that-is-at-least-32-bytes", "refresh-secret-that-is-at-least-32-bytes", 600_000, 3_600_000);

    private final JwtService jwtService = serviceAt(NOW);

    @Test
    void readsBackUserId() {
        assertThat(readAccess(jwtService, jwtService.createAccessToken(42L))).isEqualTo(42L);
        assertThat(jwtService.readRefreshToken(jwtService.createRefreshToken(42L))).isEqualTo(42L);
    }

    @Test
    void expiresEachTokenAfterItsOwnLifetime() {
        String accessToken = jwtService.createAccessToken(42L);
        String refreshToken = jwtService.createRefreshToken(42L);

        assertThat(readAccess(serviceAt(NOW.plusSeconds(599)), accessToken)).isEqualTo(42L);
        assertRejectedAccess(serviceAt(NOW.plusSeconds(601)), accessToken);
        assertThat(serviceAt(NOW.plusSeconds(3599)).readRefreshToken(refreshToken)).isEqualTo(42L);
        assertRejected(() -> serviceAt(NOW.plusSeconds(3601)).readRefreshToken(refreshToken));
    }

    @Test
    void rejectsTheOtherTokenKind() {
        assertRejectedAccess(jwtService, jwtService.createRefreshToken(42L));
        assertRejected(() -> jwtService.readRefreshToken(jwtService.createAccessToken(42L)));
    }

    @Test
    void rejectsTokenWithChangedPayload() {
        String[] original = jwtService.createAccessToken(42L).split("\\.");
        String[] other = jwtService.createAccessToken(43L).split("\\.");

        assertRejectedAccess(jwtService, original[0] + "." + other[1] + "." + original[2]);
    }

    @Test
    void rejectsUnsignedToken() {
        String token = new PlainJWT(new JWTClaimsSet.Builder().subject("42").build()).serialize();

        assertRejectedAccess(jwtService, token);
    }

    @Test
    void rejectsSignedTokenWithoutExpiry() throws Exception {
        SignedJWT token = new SignedJWT(new JWSHeader(JWSAlgorithm.HS256),
                new JWTClaimsSet.Builder().subject("42").build());
        token.sign(new MACSigner(PROPERTIES.accessSecret()));

        assertRejectedAccess(jwtService, token.serialize());
    }

    private static JwtService serviceAt(Instant instant) {
        return new JwtService(PROPERTIES, Clock.fixed(instant, ZoneOffset.UTC));
    }

    private static Long readAccess(JwtService service, String token) {
        return Long.valueOf(service.accessTokenDecoder().decode(token).getSubject());
    }

    private static void assertRejectedAccess(JwtService service, String token) {
        assertThatExceptionOfType(JwtException.class).isThrownBy(() -> service.accessTokenDecoder().decode(token));
    }

    private static void assertRejected(Runnable read) {
        assertThatExceptionOfType(BadCredentialsException.class)
                .isThrownBy(read::run)
                .withMessage("Invalid or expired token");
    }
}
