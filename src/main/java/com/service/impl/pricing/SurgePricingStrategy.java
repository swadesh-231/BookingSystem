package com.service.impl.pricing;

import com.entity.Inventory;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

@Component
public class SurgePricingStrategy implements PricingStrategy {

    @Override
    public BigDecimal multiplierFor(Inventory inventory) {
        return inventory.getSurgeFactor();
    }
}
