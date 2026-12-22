package com.dto.hotel;

import com.dto.validation.NoNullCharacters;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

public record HotelRequest(
        @NotBlank @Size(max = 255) @NoNullCharacters String name,
        @NotBlank @Size(max = 100) @NoNullCharacters String city,
        List<@NotBlank @NoNullCharacters String> photos,
        List<@NotBlank @NoNullCharacters String> amenities,
        @NotNull @Valid ContactInfoRequest contactInfo) {
}
