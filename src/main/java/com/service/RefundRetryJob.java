package com.service;

import com.entity.enums.PaymentStatus;
import com.repository.PaymentRepository;
import com.utils.IndependentSteps;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.concurrent.TimeUnit;

@Component
@RequiredArgsConstructor
public class RefundRetryJob {

    private final PaymentRepository paymentRepository;
    private final PaymentService paymentService;

    @Scheduled(fixedDelay = 5, timeUnit = TimeUnit.MINUTES)
    public void retryRefunds() {
        IndependentSteps.run("refund payment",
                paymentRepository.findIdsByStatus(PaymentStatus.REFUND_PENDING), paymentService::refund);
    }
}
