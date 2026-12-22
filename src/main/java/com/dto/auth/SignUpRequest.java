package com.dto.auth;

import com.dto.validation.MaxUtf8Bytes;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record SignUpRequest(
        @NotBlank @Size(max = 255) @Pattern(regexp = "[^\\x00]*", message = "must not contain null characters") String name,
        @NotBlank @Email @Size(max = 255) String email,
        @NotBlank @Size(min = 8) @MaxUtf8Bytes(72) String password) {
}
