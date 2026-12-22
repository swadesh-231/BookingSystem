package com.dto.validation;

import com.dto.inventory.InventoryUpdateRequest;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

public class AtLeastOneChangeValidator implements ConstraintValidator<AtLeastOneChange, InventoryUpdateRequest> {

    @Override
    public boolean isValid(InventoryUpdateRequest request, ConstraintValidatorContext context) {
        return request.surgeFactor() != null || request.closed() != null;
    }
}
