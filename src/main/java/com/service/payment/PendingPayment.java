package com.service.payment;

import java.util.Optional;

public record PendingPayment(CheckoutRequest request, Optional<CheckoutSession> session) {
}
