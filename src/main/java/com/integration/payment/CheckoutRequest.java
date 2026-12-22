package com.integration.payment;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record CheckoutRequest(Long paymentId, UUID reference, Long bookingId, BigDecimal amount, String currency,
                              String description, String customerEmail, Instant expiresAt) {
}
