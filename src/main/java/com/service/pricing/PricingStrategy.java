package com.service.pricing;

import com.entity.Inventory;

import java.math.BigDecimal;

public interface PricingStrategy {

    BigDecimal multiplierFor(Inventory inventory);
}
