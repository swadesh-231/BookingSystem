package com.service;

import com.dto.booking.BookingRequest;
import com.dto.booking.BookingResponse;
import com.dto.booking.BookingStatusResponse;

import java.util.List;
import java.util.Set;

public interface BookingService {

    BookingResponse reserve(Long userId, BookingRequest request);

    BookingResponse addGuests(Long userId, Long bookingId, Set<Long> guestIds);

    BookingStatusResponse getStatus(Long userId, Long bookingId);

    List<BookingResponse> getBookings(Long userId);
}
