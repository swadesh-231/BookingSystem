package com.service.impl;

import com.repository.HotelRepository;
import com.util.IndependentSteps;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class InventoryHorizonJob {

    private final HotelRepository hotelRepository;
    private final InventoryHorizon inventoryHorizon;

    @Scheduled(cron = "0 5 0 * * *", zone = "${app.time-zone}")
    public void extendInventory() {
        IndependentSteps.run("extend inventory of hotel", hotelRepository.findActiveIds(), inventoryHorizon::extend);
    }
}
