package com.dto.payment;

import com.entity.enums.PaymentStatus;
import org.jspecify.annotations.Nullable;

import java.math.BigDecimal;
import java.time.LocalDate;

public record PaymentPageResponse(PaymentStatus status, String hotelName, LocalDate checkInDate,
                                  LocalDate checkOutDate, int roomsCount, BigDecimal amount, String currency,
                                  @Nullable String checkoutUrl) {
}
