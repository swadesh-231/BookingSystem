package com.controller.auth;

import com.dto.auth.LoginRequest;
import com.dto.auth.LoginResponse;
import com.dto.auth.SignUpRequest;
import com.dto.user.UserResponse;
import com.security.dto.AuthTokens;
import com.security.jwt.JwtProperties;
import com.security.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.time.Duration;

@RestController
@RequestMapping("/auth")
public class AuthController {

    private static final String REFRESH_COOKIE = "refreshToken";

    private final AuthService authService;
    private final Duration refreshCookieLifetime;
    private final String refreshCookiePath;
    private final boolean refreshCookieSecure;

    public AuthController(AuthService authService, JwtProperties jwtProperties,
                          @Value("${server.servlet.context-path}") String contextPath,
                          @Value("${app.refresh-cookie-secure}") boolean refreshCookieSecure) {
        this.authService = authService;
        this.refreshCookieLifetime = Duration.ofMillis(jwtProperties.refreshTokenExpirationMs());
        this.refreshCookiePath = contextPath + "/auth";
        this.refreshCookieSecure = refreshCookieSecure;
    }

    @PostMapping("/signup")
    @ResponseStatus(HttpStatus.CREATED)
    public UserResponse signUp(@Valid @RequestBody SignUpRequest request) {
        return authService.signUp(request);
    }

    @PostMapping("/login")
    public ResponseEntity<LoginResponse> logIn(@Valid @RequestBody LoginRequest request) {
        AuthTokens tokens = authService.logIn(request);
        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, refreshCookie(tokens.refreshToken()).toString())
                .body(new LoginResponse(tokens.accessToken()));
    }

    @PostMapping("/refresh")
    public LoginResponse refresh(@CookieValue(name = REFRESH_COOKIE, required = false) String refreshToken) {
        if (refreshToken == null) {
            throw new BadCredentialsException("Refresh token is missing");
        }
        return new LoginResponse(authService.refreshAccessToken(refreshToken));
    }

    private ResponseCookie refreshCookie(String refreshToken) {
        return ResponseCookie.from(REFRESH_COOKIE, refreshToken)
                .httpOnly(true)
                .secure(refreshCookieSecure)
                .sameSite("Strict")
                .path(refreshCookiePath)
                .maxAge(refreshCookieLifetime)
                .build();
    }
}
