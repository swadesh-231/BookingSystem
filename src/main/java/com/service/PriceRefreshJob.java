package com.service;

import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class PriceRefreshJob {

    private final ActiveHotels activeHotels;
    private final HotelPrices hotelPrices;

    @Scheduled(cron = "0 0 * * * *", zone = "${app.time-zone}")
    public void refreshPrices() {
        activeHotels.forEach("refresh prices", hotelPrices::refresh);
    }
}
