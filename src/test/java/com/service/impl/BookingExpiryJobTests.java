package com.service.impl;

import com.BookingFixture;
import com.entity.enums.BookingStatus;
import org.junit.jupiter.api.RepeatedTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.Duration;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class BookingExpiryJobTests extends BookingFixture {

    @Autowired
    private BookingExpiryJob job;

    @Test
    void releasesUnpaidBookingsWhenTheHoldEnds() throws Exception {
        Long reserved = reserved(asha, 2, 2);
        Long guestsAdded = withGuests(ravi, 1, 1);
        clock.advance(Duration.ofMinutes(9));
        Long recent = reserved(asha, 1, 1);

        job.expireBookings();
        assertThat(List.of(statusOf(reserved), statusOf(guestsAdded))).containsExactly("RESERVED", "GUESTS_ADDED");

        clock.advance(Duration.ofMinutes(1));
        job.expireBookings();

        assertThat(List.of(statusOf(reserved), statusOf(guestsAdded), statusOf(recent)))
                .containsExactly("EXPIRED", "EXPIRED", "RESERVED");
        assertThat(counts()).containsExactly("2026-04-01 reserved 1 booked 0");
        expectCountsToMatchBookings();
    }

    @Test
    void releasesUnitsOnce() throws Exception {
        reserved(asha, 1, 2);
        clock.advance(Duration.ofMinutes(10));
        reserved(ravi, 1, 2);

        job.expireBookings();
        job.expireBookings();

        assertThat(counts()).containsExactly("2026-04-01 reserved 2 booked 0");
        expectCountsToMatchBookings();
    }

    @RepeatedTest(3)
    void releasesUnitsOnceWhenJobsRace() throws Exception {
        for (int i = 0; i < 4; i++) {
            reserved(asha, 3, 1);
        }
        clock.advance(Duration.ofMinutes(10));
        CyclicBarrier start = new CyclicBarrier(4);
        Callable<Void> run = () -> {
            start.await();
            job.expireBookings();
            return null;
        };

        try (var executor = Executors.newFixedThreadPool(4)) {
            for (Future<Void> result : executor.invokeAll(Collections.nCopies(4, run))) {
                result.get();
            }
        }

        assertThat(counts()).isEmpty();
        expectCountsToMatchBookings();
    }

    @Test
    void releasesClosedDates() throws Exception {
        Long booking = reserved(asha, 2, 1);
        jdbc.update("update inventory set closed = true where date = '2026-04-02'");
        clock.advance(Duration.ofMinutes(10));

        job.expireBookings();

        assertThat(statusOf(booking)).isEqualTo("EXPIRED");
        assertThat(counts()).isEmpty();
    }

    @ParameterizedTest
    @EnumSource(value = BookingStatus.class, names = {"CONFIRMED", "CANCELLED", "EXPIRED"})
    void leavesFinishedBookingsAlone(BookingStatus finished) throws Exception {
        Long booking = createBooking(asha, room, finished, CHECK_IN, CHECK_IN.plusDays(1), 1);
        clock.advance(Duration.ofDays(1));

        job.expireBookings();

        assertThat(statusOf(booking)).isEqualTo(finished.name());
        assertThat(counts()).isEmpty();
    }

    @Test
    void makesRoomForNewReservations() throws Exception {
        reserved(asha, 1, 5);
        reserve(ravi, CHECK_IN, CHECK_IN.plusDays(1), 1).andExpect(status().isConflict());
        clock.advance(Duration.ofMinutes(10));

        job.expireBookings();

        reserve(ravi, CHECK_IN, CHECK_IN.plusDays(1), 1).andExpect(status().isOk());
    }

    @Test
    void continuesAfterOneBookingFails() throws Exception {
        Long broken = createBooking(asha, room, BookingStatus.RESERVED, CHECK_IN, CHECK_IN.plusDays(1), 1);
        Long healthy = reserved(asha, 2, 1);
        jdbc.update("update inventory set reserved_count = 0 where date = ?", CHECK_IN);
        jdbc.update("update bookings set check_in_date = ? where id = ?", CHECK_IN.plusDays(1), healthy);
        clock.advance(Duration.ofMinutes(10));

        job.expireBookings();

        assertThat(statusOf(broken)).isEqualTo("RESERVED");
        assertThat(statusOf(healthy)).isEqualTo("EXPIRED");
    }
}
