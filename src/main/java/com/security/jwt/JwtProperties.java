package com.security.jwt;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.nio.charset.StandardCharsets;

@ConfigurationProperties("security.jwt")
public record JwtProperties(String accessSecret, String refreshSecret,
                            long accessTokenExpirationMs, long refreshTokenExpirationMs) {

    private static final int MIN_SECRET_BYTES = 32;

    public JwtProperties {
        requireLongSecret("access-secret", accessSecret);
        requireLongSecret("refresh-secret", refreshSecret);
        if (accessSecret.equals(refreshSecret)) {
            throw new IllegalArgumentException("security.jwt secrets must differ");
        }
        if (accessTokenExpirationMs <= 0 || refreshTokenExpirationMs <= 0) {
            throw new IllegalArgumentException("security.jwt token lifetimes must be positive");
        }
    }

    @Override
    public String toString() {
        return "JwtProperties[accessTokenExpirationMs=" + accessTokenExpirationMs
                + ", refreshTokenExpirationMs=" + refreshTokenExpirationMs + "]";
    }

    private static void requireLongSecret(String name, String secret) {
        if (secret == null || secret.getBytes(StandardCharsets.UTF_8).length < MIN_SECRET_BYTES) {
            throw new IllegalArgumentException(
                    "security.jwt." + name + " must be at least " + MIN_SECRET_BYTES + " bytes");
        }
    }
}
