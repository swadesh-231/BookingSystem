package com.dto.validation;

import com.dto.booking.Stay;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

public class StayValidator implements ConstraintValidator<ValidStay, Stay> {

    private int maxNights;

    @Override
    public void initialize(ValidStay constraint) {
        maxNights = constraint.maxNights();
    }

    @Override
    public boolean isValid(Stay stay, ConstraintValidatorContext context) {
        if (stay.checkInDate() == null || stay.checkOutDate() == null
                || stay.nights() >= 1 && stay.nights() <= maxNights) {
            return true;
        }
        context.disableDefaultConstraintViolation();
        context.buildConstraintViolationWithTemplate(context.getDefaultConstraintMessageTemplate())
                .addPropertyNode("checkOutDate")
                .addConstraintViolation();
        return false;
    }
}
