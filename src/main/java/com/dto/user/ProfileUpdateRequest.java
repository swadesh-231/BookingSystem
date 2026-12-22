package com.dto.user;

import com.dto.validation.NoNullCharacters;
import com.dto.validation.NullOrNotBlank;
import com.dto.validation.StorableDate;
import com.entity.enums.Gender;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record ProfileUpdateRequest(
        @NullOrNotBlank @Size(max = 255) @NoNullCharacters String name,
        @Past @StorableDate LocalDate dateOfBirth,
        Gender gender) {
}
