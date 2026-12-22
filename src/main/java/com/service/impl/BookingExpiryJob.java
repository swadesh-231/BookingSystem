package com.service.impl;

import com.entity.enums.BookingStatus;
import com.repository.BookingRepository;
import com.service.PaymentService;
import com.util.IndependentSteps;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.util.Set;
import java.util.concurrent.TimeUnit;

@Component
@RequiredArgsConstructor
public class BookingExpiryJob {

    private final BookingRepository bookingRepository;
    private final BookingExpiry bookingExpiry;
    private final PaymentService paymentService;
    private final Clock clock;

    @Scheduled(fixedDelay = 1, timeUnit = TimeUnit.MINUTES)
    public void expireBookings() {
        IndependentSteps.run("expire booking",
                bookingRepository.findIdsToExpire(BookingExpiry.WAITING_FOR_GUEST, clock.instant()),
                bookingExpiry::expire);
        IndependentSteps.run("expire payment of booking",
                bookingRepository.findIdsToExpire(Set.of(BookingStatus.PAYMENTS_PENDING), clock.instant()),
                paymentService::expirePayment);
    }
}
