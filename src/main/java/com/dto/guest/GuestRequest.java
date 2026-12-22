package com.dto.guest;

import com.dto.validation.NoNullCharacters;
import com.dto.validation.StorableDate;
import com.entity.enums.Gender;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record GuestRequest(
        @NotBlank @Size(max = 150) @NoNullCharacters String name,
        Gender gender,
        @Past @StorableDate LocalDate dateOfBirth) {
}
