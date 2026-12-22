package com.service.payment;

import java.math.BigDecimal;
import java.time.Instant;

public record CheckoutRequest(Long paymentId, Long bookingId, BigDecimal amount, String currency,
                              String description, String customerEmail, Instant expiresAt) {
}
