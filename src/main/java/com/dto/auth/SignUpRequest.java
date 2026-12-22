package com.dto.auth;

import com.dto.validation.MaxUtf8Bytes;
import com.dto.validation.NoNullCharacters;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record SignUpRequest(
        @NotBlank @Size(max = 255) @NoNullCharacters String name,
        @NotBlank @Email @Size(max = 255) String email,
        @NotBlank @Size(min = 8) @MaxUtf8Bytes(72) String password) {
}
