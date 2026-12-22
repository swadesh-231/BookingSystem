package com.config;

import org.junit.jupiter.api.Test;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.builder.SpringApplicationBuilder;

import java.time.Clock;
import java.time.ZoneId;

import static org.assertj.core.api.Assertions.assertThat;

class ClockConfigTests {

    @Test
    void usesIndianTimeByDefault() {
        assertThat(clockZone()).isEqualTo(ZoneId.of("Asia/Kolkata"));
    }

    @Test
    void usesConfiguredTimeZone() {
        assertThat(clockZone("--app.time-zone=Europe/Paris")).isEqualTo(ZoneId.of("Europe/Paris"));
    }

    private ZoneId clockZone(String... arguments) {
        try (var context = new SpringApplicationBuilder(ClockConfig.class)
                .web(WebApplicationType.NONE)
                .run(arguments)) {
            return context.getBean(Clock.class).getZone();
        }
    }
}
