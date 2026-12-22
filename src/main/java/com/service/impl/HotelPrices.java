package com.service.impl;

import com.entity.Inventory;
import com.repository.HotelMinPriceRepository;
import com.repository.HotelRepository;
import com.repository.InventoryPriceRepository;
import com.repository.InventoryPriceRepository.PriceChange;
import com.repository.InventoryRepository;
import com.service.impl.pricing.PriceCalculator;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Component
@RequiredArgsConstructor
public class HotelPrices {

    private final HotelRepository hotelRepository;
    private final InventoryRepository inventoryRepository;
    private final InventoryPriceRepository inventoryPriceRepository;
    private final HotelMinPriceRepository minPriceRepository;
    private final PriceCalculator priceCalculator;
    private final Clock clock;

    @Transactional
    public void refresh(Long hotelId) {
        hotelRepository.findAndLockById(hotelId);
        LocalDate today = LocalDate.now(clock);
        inventoryPriceRepository.update(findChanges(hotelId, today));
        minPriceRepository.deleteOutdated(hotelId, today);
        minPriceRepository.refresh(hotelId, today);
    }

    private List<PriceChange> findChanges(Long hotelId, LocalDate today) {
        List<PriceChange> changes = new ArrayList<>();
        for (Inventory inventory : inventoryRepository.findWithRoomsByHotel(hotelId, today)) {
            BigDecimal price = priceCalculator.calculatePrice(inventory);
            if (price.compareTo(inventory.getPrice()) != 0) {
                changes.add(new PriceChange(inventory.getId(), price));
            }
        }
        return changes;
    }
}
