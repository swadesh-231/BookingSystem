package com.dto.hotel;

import com.dto.booking.Stay;
import com.dto.validation.StorableDate;
import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;

public record HotelInfoRequest(
        @NotNull @FutureOrPresent @StorableDate LocalDate checkInDate,
        @NotNull @StorableDate LocalDate checkOutDate,
        @NotNull @Min(1) Integer roomsCount) implements Stay {
}
