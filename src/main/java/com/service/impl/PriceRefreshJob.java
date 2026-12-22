package com.service.impl;

import com.repository.HotelRepository;
import com.util.IndependentSteps;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class PriceRefreshJob {

    private final HotelRepository hotelRepository;
    private final HotelPrices hotelPrices;

    @Scheduled(cron = "0 0 * * * *", zone = "${app.time-zone}")
    public void refreshPrices() {
        IndependentSteps.run("refresh prices of hotel", hotelRepository.findActiveIds(), hotelPrices::refresh);
    }
}
