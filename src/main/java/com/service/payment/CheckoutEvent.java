package com.service.payment;

public record CheckoutEvent(boolean paid, String sessionId, String reference, String providerPaymentId)
        implements PaymentEvent {
}
