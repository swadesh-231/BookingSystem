package com.service.impl;

import com.entity.Booking;
import com.exception.ResourceNotFoundException;
import com.repository.BookingRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Component;

import java.util.Optional;

@Component
@RequiredArgsConstructor
public class BookingOwnership {

    private final BookingRepository bookingRepository;

    public Booking find(Long userId, Long bookingId) {
        return requireOwner(userId, bookingRepository.findById(bookingId));
    }

    public Booking findAndLock(Long userId, Long bookingId) {
        return requireOwner(userId, bookingRepository.findAndLockById(bookingId));
    }

    private Booking requireOwner(Long userId, Optional<Booking> found) {
        Booking booking = found.orElseThrow(() -> new ResourceNotFoundException("Booking not found"));
        if (!booking.getUser().getId().equals(userId)) {
            throw new AccessDeniedException("Booking belongs to another user");
        }
        return booking;
    }
}
