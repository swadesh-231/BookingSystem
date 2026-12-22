package com.dto.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import org.springframework.util.ReflectionUtils;

import java.time.LocalDate;

public class DateOrderValidator implements ConstraintValidator<DateOrder, Record> {

    private DateOrder constraint;

    @Override
    public void initialize(DateOrder constraint) {
        this.constraint = constraint;
    }

    @Override
    public boolean isValid(Record value, ConstraintValidatorContext context) {
        LocalDate start = read(value, constraint.start());
        LocalDate end = read(value, constraint.end());
        if (start == null || end == null || !end.isBefore(start)) {
            return true;
        }
        context.disableDefaultConstraintViolation();
        context.buildConstraintViolationWithTemplate(context.getDefaultConstraintMessageTemplate())
                .addPropertyNode(constraint.end())
                .addConstraintViolation();
        return false;
    }

    private LocalDate read(Record value, String component) {
        return (LocalDate) ReflectionUtils.invokeMethod(
                ReflectionUtils.findMethod(value.getClass(), component), value);
    }
}
