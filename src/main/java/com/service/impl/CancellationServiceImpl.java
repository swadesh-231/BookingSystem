package com.service.impl;

import com.service.CancellationService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class CancellationServiceImpl implements CancellationService {

    private final PaymentRecords paymentRecords;
    private final Refunds refunds;

    @Override
    public void cancel(Long userId, Long bookingId) {
        Long paymentId = paymentRecords.cancelBooking(userId, bookingId);
        refunds.refundOrLeaveToJob(paymentId);
    }
}
