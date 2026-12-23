package com.config;

import org.jspecify.annotations.NonNull;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.util.StringUtils;

import java.nio.charset.StandardCharsets;

@ConfigurationProperties("app.hotel-manager")
public record HotelManagerProperties(String email, String password) {

    private static final int MIN_PASSWORD_LENGTH = 8;
    private static final int MAX_PASSWORD_BYTES = 72;

    public HotelManagerProperties {
        if (StringUtils.hasText(email) != StringUtils.hasText(password)) {
            throw new IllegalArgumentException("app.hotel-manager needs both email and password, or neither");
        }
        if (StringUtils.hasText(password) && (password.length() < MIN_PASSWORD_LENGTH
                || password.getBytes(StandardCharsets.UTF_8).length > MAX_PASSWORD_BYTES)) {
            throw new IllegalArgumentException("app.hotel-manager.password must have 8 characters to 72 bytes");
        }
    }

    public boolean isConfigured() {
        return StringUtils.hasText(email);
    }

    @Override
    public @NonNull String toString() {
        return "HotelManagerProperties[configured=" + isConfigured() + "]";
    }
}
