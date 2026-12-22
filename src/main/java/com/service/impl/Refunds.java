package com.service.impl;

import com.exception.PaymentGatewayException;
import com.integration.payment.PaymentGateway;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class Refunds {

    private final PaymentRecords paymentRecords;
    private final PaymentGateway paymentGateway;

    public void refund(Long paymentId) {
        paymentRecords.findPaymentToRefund(paymentId).ifPresent(providerPaymentId -> {
            paymentGateway.refund(providerPaymentId);
            paymentRecords.markRefunded(paymentId);
        });
    }

    public void refundOrLeaveToJob(Long paymentId) {
        try {
            refund(paymentId);
        } catch (PaymentGatewayException exception) {
            log.warn("Refund of payment {} will be retried", paymentId, exception);
        }
    }
}
