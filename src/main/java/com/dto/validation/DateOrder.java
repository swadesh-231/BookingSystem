package com.dto.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = DateOrderValidator.class)
public @interface DateOrder {

    String start();

    String end();

    boolean allowSameDay() default true;

    String message() default "must not be before {start}";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
