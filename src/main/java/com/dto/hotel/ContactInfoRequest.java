package com.dto.hotel;

import com.dto.validation.NoNullCharacters;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Size;

public record ContactInfoRequest(
        @Size(max = 500) @NoNullCharacters String address,
        @Size(max = 20) @NoNullCharacters String phoneNumber,
        @Email @Size(max = 255) @NoNullCharacters String email,
        @Size(max = 255) @NoNullCharacters String location) {
}
