package com.dto.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = StayValidator.class)
public @interface ValidStay {

    int maxNights() default 90;

    String message() default "must be 1 to {maxNights} nights after checkInDate";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
