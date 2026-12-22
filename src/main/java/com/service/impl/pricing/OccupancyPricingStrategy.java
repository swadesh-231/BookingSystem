package com.service.impl.pricing;

import com.entity.Inventory;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

@Component
public class OccupancyPricingStrategy implements PricingStrategy {

    private static final BigDecimal THRESHOLD = new BigDecimal("0.80");
    private static final BigDecimal MULTIPLIER = new BigDecimal("1.20");

    @Override
    public BigDecimal multiplierFor(Inventory inventory) {
        BigDecimal threshold = THRESHOLD.multiply(BigDecimal.valueOf(inventory.getTotalCount()));
        boolean almostFull = BigDecimal.valueOf(inventory.getBookedCount()).compareTo(threshold) > 0;
        return almostFull ? MULTIPLIER : BigDecimal.ONE;
    }
}
