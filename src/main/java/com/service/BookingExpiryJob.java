package com.service;

import com.repository.BookingRepository;
import com.utils.IndependentSteps;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.util.concurrent.TimeUnit;

@Component
@RequiredArgsConstructor
public class BookingExpiryJob {

    private final BookingRepository bookingRepository;
    private final BookingExpiry bookingExpiry;
    private final Clock clock;

    @Scheduled(fixedDelay = 1, timeUnit = TimeUnit.MINUTES)
    public void expireBookings() {
        IndependentSteps.run("expire booking",
                bookingRepository.findIdsToExpire(BookingExpiry.WAITING_FOR_GUEST, clock.instant()),
                bookingExpiry::expire);
    }
}
