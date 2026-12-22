package com.service;

import com.repository.HotelRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class InventoryHorizonJob {

    private final HotelRepository hotelRepository;
    private final InventoryHorizon inventoryHorizon;

    @Scheduled(cron = "0 5 0 * * *", zone = "${app.time-zone}")
    public void extendInventory() {
        for (Long hotelId : hotelRepository.findActiveIds()) {
            try {
                inventoryHorizon.extend(hotelId);
            } catch (RuntimeException exception) {
                log.error("Could not extend inventory of hotel {}", hotelId, exception);
            }
        }
    }
}
