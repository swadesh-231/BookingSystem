package com.service.impl;

import com.integration.payment.CheckoutRequest;
import com.integration.payment.CheckoutSession;

import java.util.Optional;

public record PendingPayment(CheckoutRequest request, Optional<CheckoutSession> session) {
}
