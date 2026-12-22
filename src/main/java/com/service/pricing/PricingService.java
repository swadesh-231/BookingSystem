package com.service.pricing;

import com.entity.Inventory;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

@Service
@RequiredArgsConstructor
@EnableConfigurationProperties(PricingProperties.class)
public class PricingService {

    private final List<PricingStrategy> strategies;

    public BigDecimal calculatePrice(Inventory inventory) {
        BigDecimal price = inventory.getRoom().getBasePrice();
        for (PricingStrategy strategy : strategies) {
            price = price.multiply(strategy.multiplierFor(inventory));
        }
        return price.setScale(2, RoundingMode.HALF_UP);
    }
}
