package com.dto.user;

import com.entity.enums.Gender;

import java.time.LocalDate;

public record UserResponse(Long id, String name, String email, Gender gender, LocalDate dateOfBirth) {
}
