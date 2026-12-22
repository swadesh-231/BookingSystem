package com.service.impl;

import com.entity.Booking;
import com.repository.InventoryRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.temporal.ChronoUnit;

@Component
@RequiredArgsConstructor
public class StayUnits {

    private final InventoryRepository inventoryRepository;

    public void reserve(Booking booking) {
        change(booking, booking.getRoomsCount(), 0);
    }

    public void confirm(Booking booking) {
        change(booking, -booking.getRoomsCount(), booking.getRoomsCount());
    }

    public void releaseReserved(Booking booking) {
        change(booking, -booking.getRoomsCount(), 0);
    }

    public void releaseBooked(Booking booking) {
        change(booking, 0, -booking.getRoomsCount());
    }

    private void change(Booking booking, int reservedChange, int bookedChange) {
        int changedNights = inventoryRepository.changeCounts(booking.getRoom().getId(),
                booking.getCheckInDate(), booking.getCheckOutDate(), reservedChange, bookedChange);
        if (changedNights != ChronoUnit.DAYS.between(booking.getCheckInDate(), booking.getCheckOutDate())) {
            throw new IllegalStateException("Inventory of the stay is incomplete");
        }
    }
}
