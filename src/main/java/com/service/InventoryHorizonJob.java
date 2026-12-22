package com.service;

import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class InventoryHorizonJob {

    private final ActiveHotels activeHotels;
    private final InventoryHorizon inventoryHorizon;

    @Scheduled(cron = "0 5 0 * * *", zone = "${app.time-zone}")
    public void extendInventory() {
        activeHotels.forEach("extend inventory", inventoryHorizon::extend);
    }
}
