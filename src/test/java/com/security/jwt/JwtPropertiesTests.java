package com.security.jwt;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

import static org.assertj.core.api.Assertions.assertThat;

class JwtPropertiesTests {

    private static final String LONG_SECRET = "0123456789-0123456789-0123456789";

    private final ApplicationContextRunner contextRunner = new ApplicationContextRunner()
            .withUserConfiguration(PropertiesConfig.class)
            .withPropertyValues(
                    "security.jwt.access-secret=" + LONG_SECRET + "-access",
                    "security.jwt.refresh-secret=" + LONG_SECRET + "-refresh",
                    "security.jwt.access-token-expiration-ms=600000",
                    "security.jwt.refresh-token-expiration-ms=3600000");

    @Test
    void acceptsLongDistinctSecrets() {
        contextRunner.run(context -> assertThat(context).hasNotFailed());
    }

    @ParameterizedTest
    @CsvSource({
            "access-secret, too-short-secret, security.jwt.access-secret must be at least 32 bytes",
            "refresh-secret, too-short-secret, security.jwt.refresh-secret must be at least 32 bytes",
            "refresh-secret, 0123456789-0123456789-0123456789-access, security.jwt secrets must differ",
            "access-token-expiration-ms, 0, security.jwt token lifetimes must be positive",
            "refresh-token-expiration-ms, -1, security.jwt token lifetimes must be positive"
    })
    void refusesToStartWithUnsafeSettings(String property, String value, String message) {
        contextRunner.withPropertyValues("security.jwt." + property + "=" + value)
                .run(context -> assertThat(context).getFailure().rootCause().hasMessage(message));
    }

    @Test
    void keepsSecretsOutOfTextForm() {
        assertThat(new JwtProperties(LONG_SECRET + "-access", LONG_SECRET + "-refresh", 1, 1).toString())
                .doesNotContain(LONG_SECRET);
    }

    @EnableConfigurationProperties(JwtProperties.class)
    static class PropertiesConfig {
    }
}
