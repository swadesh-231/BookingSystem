package com.service.impl.pricing;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.LocalDate;
import java.util.Set;

@ConfigurationProperties("app.pricing")
public record PricingProperties(Set<LocalDate> holidays) {

    public PricingProperties {
        holidays = holidays == null ? Set.of() : Set.copyOf(holidays);
    }
}
