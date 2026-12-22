package com.integration.payment;

public record CheckoutEvent(boolean paid, String sessionId, String reference, String providerPaymentId)
        implements PaymentEvent {
}
