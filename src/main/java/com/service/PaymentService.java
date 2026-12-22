package com.service;

import com.dto.payment.PaymentInitResponse;

public interface PaymentService {

    PaymentInitResponse startPayment(Long userId, Long bookingId);

    void handleWebhook(String payload, String signature);

    void expirePayment(Long bookingId);

    void refund(Long paymentId);
}
