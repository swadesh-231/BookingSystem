package com.integration.payment;

public record RefundFailedEvent(String providerPaymentId) implements PaymentEvent {
}
