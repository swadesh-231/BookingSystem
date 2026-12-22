package com.service.impl.pricing;

import com.entity.Inventory;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

@Component
@RequiredArgsConstructor
public class HolidayPricingStrategy implements PricingStrategy {

    private static final BigDecimal MULTIPLIER = new BigDecimal("1.25");

    private final PricingProperties properties;

    @Override
    public BigDecimal multiplierFor(Inventory inventory) {
        return properties.holidays().contains(inventory.getDate()) ? MULTIPLIER : BigDecimal.ONE;
    }
}
