package com.service.payment;

public sealed interface PaymentEvent permits CheckoutEvent, RefundFailedEvent {
}
