package com.dto.booking;

import com.dto.guest.GuestResponse;
import com.entity.enums.BookingStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public record BookingResponse(Long id, int roomsCount, LocalDate checkInDate, LocalDate checkOutDate,
                              BookingStatus bookingStatus, BigDecimal amount, List<GuestResponse> guests,
                              Instant createdAt, Instant updatedAt, Instant expiresAt) {
}
