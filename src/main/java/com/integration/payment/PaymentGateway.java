package com.integration.payment;

public interface PaymentGateway {

    CheckoutSession createSession(CheckoutRequest request);

    boolean expireSession(String sessionId);

    void refund(String providerPaymentId);
}
