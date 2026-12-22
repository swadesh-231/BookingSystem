package com.service.impl;

import com.entity.Booking;
import com.entity.enums.BookingStatus;
import com.repository.BookingRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.util.EnumSet;
import java.util.Set;

@Component
@RequiredArgsConstructor
public class BookingExpiry {

    static final Set<BookingStatus> WAITING_FOR_GUEST = EnumSet.of(BookingStatus.RESERVED, BookingStatus.GUESTS_ADDED);

    private final BookingRepository bookingRepository;
    private final StayUnits stayUnits;
    private final Clock clock;

    @Transactional
    public void expire(Long bookingId) {
        bookingRepository.findAndLockById(bookingId)
                .filter(booking -> WAITING_FOR_GUEST.contains(booking.getBookingStatus()))
                .filter(booking -> booking.isHoldOver(clock.instant()))
                .ifPresent(this::release);
    }

    private void release(Booking booking) {
        stayUnits.releaseReserved(booking);
        booking.setBookingStatus(BookingStatus.EXPIRED);
    }
}
