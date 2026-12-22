package com.dto.hotel;

import com.dto.booking.Stay;
import com.dto.validation.NoNullCharacters;
import com.dto.validation.StorableDate;
import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;

public record HotelSearchRequest(
        @NotBlank @NoNullCharacters String city,
        @NotNull @FutureOrPresent @StorableDate LocalDate checkInDate,
        @NotNull @StorableDate LocalDate checkOutDate,
        @NotNull @Min(1) Integer roomsCount,
        @Min(0) @Max(1_000_000) Integer page,
        @Min(1) @Max(50) Integer size) implements Stay {

    private static final int DEFAULT_PAGE_SIZE = 10;

    public HotelSearchRequest {
        page = page == null ? 0 : page;
        size = size == null ? DEFAULT_PAGE_SIZE : size;
    }
}
