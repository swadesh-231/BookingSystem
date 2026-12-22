package com.controller.auth;

import com.dto.auth.LoginRequest;
import com.dto.auth.LoginResponse;
import com.dto.auth.SignUpRequest;
import com.dto.user.UserResponse;
import com.security.dto.AuthTokens;
import com.security.jwt.JwtProperties;
import com.security.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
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
    @Operation(summary = "Create a new account", tags = "Auth")
    @ApiResponse(responseCode = "201", useReturnTypeSchema = true)
    public ResponseEntity<UserResponse> signUp(@Valid @RequestBody SignUpRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(authService.signUp(request));
    }

    @PostMapping("/login")
    @Operation(summary = "Log in", tags = "Auth")
    public ResponseEntity<LoginResponse> logIn(@Valid @RequestBody LoginRequest request) {
        AuthTokens tokens = authService.logIn(request);
        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, refreshCookie(tokens.refreshToken()).toString())
                .body(new LoginResponse(tokens.accessToken()));
    }

    @PostMapping("/refresh")
    @Operation(summary = "Get a new access token with the refresh cookie", tags = "Auth")
    public ResponseEntity<LoginResponse> refresh(
            @CookieValue(name = REFRESH_COOKIE, required = false) String refreshToken) {
        if (refreshToken == null) {
            throw new BadCredentialsException("Refresh token is missing");
        }
        return ResponseEntity.ok(new LoginResponse(authService.refreshAccessToken(refreshToken)));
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
