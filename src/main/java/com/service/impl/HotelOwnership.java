package com.service.impl;

import com.entity.Hotel;
import com.exception.ResourceNotFoundException;
import com.repository.HotelRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Component;

import java.util.Optional;

@Component
@RequiredArgsConstructor
public class HotelOwnership {

    private final HotelRepository hotelRepository;

    public Hotel find(Long userId, Long hotelId) {
        return requireOwner(userId, hotelRepository.findById(hotelId));
    }

    public Hotel findAndLock(Long userId, Long hotelId) {
        return requireOwner(userId, hotelRepository.findAndLockById(hotelId));
    }

    private Hotel requireOwner(Long userId, Optional<Hotel> found) {
        Hotel hotel = found.orElseThrow(() -> new ResourceNotFoundException("Hotel not found"));
        if (!hotel.getOwner().getId().equals(userId)) {
            throw new AccessDeniedException("Hotel belongs to another manager");
        }
        return hotel;
    }
}
