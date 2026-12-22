package com.service.impl.pricing;

import com.entity.Inventory;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

@Component
@RequiredArgsConstructor
@EnableConfigurationProperties(PricingProperties.class)
public class PriceCalculator {

    private final List<PricingStrategy> strategies;

    public BigDecimal calculatePrice(Inventory inventory) {
        BigDecimal price = inventory.getRoom().getBasePrice();
        for (PricingStrategy strategy : strategies) {
            price = price.multiply(strategy.multiplierFor(inventory));
        }
        return price.setScale(2, RoundingMode.HALF_UP);
    }
}
