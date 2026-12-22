package com.service.impl;

import com.entity.Hotel;
import com.repository.HotelRepository;
import com.repository.InventoryRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;

@Component
@RequiredArgsConstructor
public class InventoryHorizon {

    private final HotelRepository hotelRepository;
    private final InventoryRepository inventoryRepository;
    private final HotelPrices hotelPrices;
    private final Clock clock;

    @Transactional
    public void extend(Long hotelId) {
        hotelRepository.findAndLockById(hotelId)
                .filter(Hotel::getActive)
                .ifPresent(hotel -> {
                    LocalDate today = LocalDate.now(clock);
                    inventoryRepository.addMissingDates(hotelId, today, today.plusYears(1));
                    hotelPrices.refresh(hotelId);
                });
    }
}
