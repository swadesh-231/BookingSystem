package com.dto.booking;

import com.dto.validation.ValidStay;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

@ValidStay
public interface Stay {

    LocalDate checkInDate();

    LocalDate checkOutDate();

    default long nights() {
        return ChronoUnit.DAYS.between(checkInDate(), checkOutDate());
    }
}
