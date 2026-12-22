package com.dto.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

import java.time.LocalDate;

public class StorableDateValidator implements ConstraintValidator<StorableDate, LocalDate> {

    private static final int MAX_YEAR = 9999;

    @Override
    public boolean isValid(LocalDate date, ConstraintValidatorContext context) {
        return date == null || date.getYear() >= 1 && date.getYear() <= MAX_YEAR;
    }
}
