package com.service;

import com.dto.payment.PaymentInitResponse;
import com.dto.payment.PaymentPageResponse;

import java.util.UUID;

public interface PaymentService {

    PaymentInitResponse startPayment(Long userId, Long bookingId);

    PaymentPageResponse getPaymentPage(UUID reference);

    void handleWebhook(String payload, String signature);

    void expirePayment(Long bookingId);
}
