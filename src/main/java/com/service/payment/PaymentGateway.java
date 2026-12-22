package com.service.payment;

public interface PaymentGateway {

    CheckoutSession createSession(CheckoutRequest request);

    boolean expireSession(String sessionId);

    void refund(Long paymentId, String providerPaymentId);
}
