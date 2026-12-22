package com.security.jwt;

import com.nimbusds.jose.jwk.source.ImmutableSecret;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.security.oauth2.jwt.JwtTimestampValidator;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;

@Service
public class JwtService {

    private final Clock clock;
    private final TokenKind accessTokens;
    private final TokenKind refreshTokens;

    public JwtService(JwtProperties properties, Clock clock) {
        this.clock = clock;
        this.accessTokens = tokenKind(properties.accessSecret(), properties.accessTokenExpirationMs());
        this.refreshTokens = tokenKind(properties.refreshSecret(), properties.refreshTokenExpirationMs());
    }

    public String createAccessToken(Long userId) {
        return create(accessTokens, userId);
    }

    public String createRefreshToken(Long userId) {
        return create(refreshTokens, userId);
    }

    public JwtDecoder accessTokenDecoder() {
        return accessTokens.decoder();
    }

    public Long readRefreshToken(String token) {
        return read(refreshTokens, token);
    }

    private String create(TokenKind kind, Long userId) {
        Instant now = clock.instant();
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .subject(userId.toString())
                .issuedAt(now)
                .expiresAt(now.plus(kind.lifetime()))
                .build();
        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
        return kind.encoder().encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
    }

    private Long read(TokenKind kind, String token) {
        try {
            return userIdOf(kind.decoder().decode(token));
        } catch (JwtException exception) {
            throw invalidToken(exception);
        }
    }

    static Long userIdOf(Jwt token) {
        try {
            return Long.valueOf(token.getSubject());
        } catch (NumberFormatException exception) {
            throw invalidToken(exception);
        }
    }

    private static BadCredentialsException invalidToken(Exception cause) {
        return new BadCredentialsException("Invalid or expired token", cause);
    }

    private TokenKind tokenKind(String secret, long lifetimeMs) {
        SecretKey key = new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
        JwtTimestampValidator timestampValidator = new JwtTimestampValidator(Duration.ZERO);
        timestampValidator.setClock(clock);
        timestampValidator.setAllowEmptyExpiryClaim(false);
        NimbusJwtDecoder decoder = NimbusJwtDecoder.withSecretKey(key).macAlgorithm(MacAlgorithm.HS256).build();
        decoder.setJwtValidator(timestampValidator);
        return new TokenKind(new NimbusJwtEncoder(new ImmutableSecret<>(key)), decoder, Duration.ofMillis(lifetimeMs));
    }

    private record TokenKind(JwtEncoder encoder, JwtDecoder decoder, Duration lifetime) {
    }
}
