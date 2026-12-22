package com.config;

import com.integration.payment.FakeStripe;
import com.stripe.StripeClient;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.builder.SpringApplicationBuilder;

import static org.assertj.core.api.Assertions.assertThat;

class StripeConfigTests {

    @AfterEach
    void clearProperties() {
        System.clearProperty("STRIPE_SECRET_KEY");
        System.clearProperty("STRIPE_API_BASE");
    }

    @Test
    void sendsSecretKeySuppliedAsSystemProperty() throws Exception {
        try (FakeStripe stripe = new FakeStripe().answer(200, "{\"object\": \"list\", \"data\": []}")) {
            System.setProperty("STRIPE_SECRET_KEY", "sk_test_from_system_property");
            System.setProperty("STRIPE_API_BASE", stripe.url());

            try (var context = new SpringApplicationBuilder(StripeConfig.class)
                    .web(WebApplicationType.NONE)
                    .run("--spring.config.location=classpath:/application.yaml")) {
                context.getBean(StripeClient.class).v1().refunds().list();
            }

            assertThat(stripe.calls()).extracting(FakeStripe.Call::authorization)
                    .containsExactly("Bearer sk_test_from_system_property");
        }
    }
}
