package com.config;

import com.stripe.Stripe;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.builder.SpringApplicationBuilder;

import static org.assertj.core.api.Assertions.assertThat;

class StripeConfigTests {

    private String originalApiKey;

    @BeforeEach
    void rememberApiKey() {
        originalApiKey = Stripe.apiKey;
        Stripe.apiKey = null;
    }

    @AfterEach
    void restoreApiKey() {
        Stripe.apiKey = originalApiKey;
        System.clearProperty("STRIPE_SECRET_KEY");
    }

    @Test
    void readsSecretKeySuppliedAsSystemProperty() {
        System.setProperty("STRIPE_SECRET_KEY", "sk_test_from_system_property");

        try (var context = new SpringApplicationBuilder(StripeConfig.class)
                .web(WebApplicationType.NONE)
                .run("--spring.config.location=classpath:/application.yaml")) {
            assertThat(Stripe.apiKey).isEqualTo("sk_test_from_system_property");
        }
    }
}
