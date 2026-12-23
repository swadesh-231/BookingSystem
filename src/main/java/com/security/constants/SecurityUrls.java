package com.security.constants;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class SecurityUrls {

    public static final String AUTH = "/auth/**";
    public static final String WEBHOOK = "/webhook/**";
    public static final String HEALTH = "/actuator/health/**";
    public static final String API_DOCS = "/v3/api-docs/**";
    public static final String SWAGGER_UI = "/swagger-ui/**";
    public static final String SWAGGER_UI_PAGE = "/swagger-ui.html";
    public static final String HOTELS = "/hotels/**";
    public static final String PAYMENT_PAGE = "/payments/*/status";
    public static final String ADMIN = "/admin/**";
    public static final String USERS = "/users/**";
    public static final String BOOKINGS = "/bookings/**";
}
