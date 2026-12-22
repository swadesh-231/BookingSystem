package com.dto.booking;

import com.dto.validation.StorableDate;
import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.time.LocalDate;

public record BookingRequest(
        @NotNull @Positive Long hotelId,
        @NotNull @Positive Long roomId,
        @NotNull @FutureOrPresent @StorableDate LocalDate checkInDate,
        @NotNull @StorableDate LocalDate checkOutDate,
        @NotNull @Min(1) Integer roomsCount) implements Stay {
}
