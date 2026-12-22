package com.service.impl.pricing;

import com.entity.Inventory;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;

@Component
@RequiredArgsConstructor
public class UrgencyPricingStrategy implements PricingStrategy {

    private static final int URGENT_DAYS = 7;
    private static final BigDecimal MULTIPLIER = new BigDecimal("1.15");

    private final Clock clock;

    @Override
    public BigDecimal multiplierFor(Inventory inventory) {
        LocalDate today = LocalDate.now(clock);
        boolean urgent = !inventory.getDate().isBefore(today)
                && inventory.getDate().isBefore(today.plusDays(URGENT_DAYS));
        return urgent ? MULTIPLIER : BigDecimal.ONE;
    }
}
