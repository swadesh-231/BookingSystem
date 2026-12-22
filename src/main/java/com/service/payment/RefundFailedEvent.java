package com.service.payment;

public record RefundFailedEvent(String providerPaymentId) implements PaymentEvent {
}
