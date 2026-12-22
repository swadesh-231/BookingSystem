package com.dto.guest;

import com.entity.enums.Gender;

import java.time.LocalDate;

public record GuestResponse(Long id, String name, Gender gender, LocalDate dateOfBirth) {
}
