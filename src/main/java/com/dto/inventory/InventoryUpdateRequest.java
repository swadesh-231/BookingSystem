package com.dto.inventory;

import com.dto.validation.AtLeastOneChange;
import com.dto.validation.DateOrder;
import com.dto.validation.StorableDate;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;
import java.time.LocalDate;

@AtLeastOneChange
@DateOrder(start = "startDate", end = "endDate")
public record InventoryUpdateRequest(
        @NotNull @FutureOrPresent @StorableDate LocalDate startDate,
        @NotNull @FutureOrPresent @StorableDate LocalDate endDate,
        @Positive @Digits(integer = 3, fraction = 2) BigDecimal surgeFactor,
        Boolean closed) {
}
