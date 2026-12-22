package com.integration.payment;

public sealed interface PaymentEvent permits CheckoutEvent, RefundFailedEvent {
}
