package com.dto.room;

import com.dto.validation.NoNullCharacters;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.util.List;

public record RoomRequest(
        @NotBlank @Size(max = 255) @NoNullCharacters String type,
        @NotNull @Positive @Digits(integer = 8, fraction = 2) BigDecimal basePrice,
        List<@NotBlank @NoNullCharacters String> photos,
        List<@NotBlank @NoNullCharacters String> amenities,
        @NotNull @Min(1) @Max(1000) Integer totalCount,
        @NotNull @Min(1) @Max(100) Integer capacity) {
}
