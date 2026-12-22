package com.controller;

import com.PaymentFixture;
import com.entity.enums.BookingStatus;
import com.exception.PaymentGatewayException;
import com.service.impl.RefundRetryJob;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.RepeatedTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.servlet.ResultActions;

import java.time.LocalTime;
import java.util.Collections;
import java.util.concurrent.Callable;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.springframework.http.HttpMethod.POST;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class CancellationAcceptanceTests extends PaymentFixture {

    @Autowired
    private RefundRetryJob refundRetryJob;

    @BeforeEach
    void stripeAccepts() {
        acceptSessions();
    }

    @Test
    void releasesEveryNightAndRefunds() throws Exception {
        Long booking = confirmed(asha, 3, 5);
        jdbc.update("update inventory set closed = true where date = '2026-04-02'");

        cancel(asha, booking).andExpect(status().isNoContent());

        assertThat(statusOf(booking)).isEqualTo("CANCELLED");
        assertThat(paymentStatusOf(booking)).isEqualTo("REFUNDED");
        assertThat(counts()).isEmpty();
        verify(paymentGateway).refund("pi_" + sessionOf(booking));
    }

    @Test
    void keepsOtherBookingsOfTheSameNights() throws Exception {
        Long booking = confirmed(asha, 2, 2);
        confirmed(ravi, 1, 1);

        cancel(asha, booking).andExpect(status().isNoContent());

        assertThat(counts()).containsExactly("2026-04-01 reserved 0 booked 1");
        expectCountsToMatchBookings();
    }

    @ParameterizedTest
    @EnumSource(value = BookingStatus.class, names = "CONFIRMED", mode = EnumSource.Mode.EXCLUDE)
    void refusesOtherStates(BookingStatus state) throws Exception {
        Long booking = createBooking(asha, room, state, CHECK_IN, CHECK_IN.plusDays(1), 1);

        cancel(asha, booking).andExpect(status().isConflict()).andExpect(jsonPath("$.error.status").value("CONFLICT"));

        assertThat(statusOf(booking)).isEqualTo(state.name());
        verify(paymentGateway, never()).refund(any());
    }

    @Test
    void allowsCancellationUntilTheDayBeforeCheckIn() throws Exception {
        Long early = confirmed(asha, 1, 1);
        Long late = confirmed(asha, 1, 1);

        clock.setInstant(CHECK_IN.minusDays(1).atTime(LocalTime.MAX).atZone(clock.getZone()).toInstant());
        cancel(asha, early).andExpect(status().isNoContent());

        clock.setInstant(CHECK_IN.atStartOfDay(clock.getZone()).toInstant());
        cancel(asha, late).andExpect(status().isConflict());

        assertThat(statusOf(late)).isEqualTo("CONFIRMED");
        expectCountsToMatchBookings();
    }

    @Test
    void staysCancelledWhileTheRefundIsRetried() throws Exception {
        Long booking = confirmed(asha, 1, 1);
        doThrow(new PaymentGatewayException("down", null)).when(paymentGateway).refund(any());

        cancel(asha, booking).andExpect(status().isNoContent());
        assertThat(statusOf(booking) + " " + paymentStatusOf(booking)).isEqualTo("CANCELLED REFUND_PENDING");

        doNothing().when(paymentGateway).refund(any());
        refundRetryJob.retryRefunds();
        assertThat(statusOf(booking) + " " + paymentStatusOf(booking)).isEqualTo("CANCELLED REFUNDED");
        assertThat(counts()).isEmpty();
    }

    @RepeatedTest(3)
    void cancelsOnceWhenRequestsRace() throws Exception {
        Long booking = confirmed(asha, 2, 1);
        confirmed(ravi, 2, 1);
        CyclicBarrier start = new CyclicBarrier(5);
        Callable<Integer> cancellation = () -> {
            start.await();
            return cancel(asha, booking).andReturn().getResponse().getStatus();
        };

        try (var executor = Executors.newFixedThreadPool(5)) {
            assertThat(executor.invokeAll(Collections.nCopies(5, cancellation)))
                    .extracting(Future::get).containsOnly(204, 409).containsOnlyOnce(204);
        }

        expectCountsToMatchBookings();
        verify(paymentGateway, times(1)).refund(any());
    }

    @Test
    void ignoresRepeatedPaymentEventAfterCancellation() throws Exception {
        Long booking = confirmed(asha, 1, 1);
        cancel(asha, booking);

        deliver("checkout.session.completed", sessionOf(booking), "paid").andExpect(status().isNoContent());

        assertThat(statusOf(booking) + " " + paymentStatusOf(booking)).isEqualTo("CANCELLED REFUNDED");
        verify(paymentGateway, times(1)).refund(any());
    }

    @Test
    void refundsAgainWhenStripeReportsLateFailure() throws Exception {
        Long booking = confirmed(asha, 1, 1);
        cancel(asha, booking);
        String failure = refundFailure("pi_" + sessionOf(booking));

        deliver(failure).andExpect(status().isNoContent());
        deliver(failure).andExpect(status().isNoContent());
        assertThat(statusOf(booking) + " " + paymentStatusOf(booking)).isEqualTo("CANCELLED REFUND_PENDING");

        refundRetryJob.retryRefunds();
        assertThat(paymentStatusOf(booking)).isEqualTo("REFUNDED");
        verify(paymentGateway, times(2)).refund("pi_" + sessionOf(booking));
        assertThat(counts()).isEmpty();
    }

    @Test
    void ignoresFailedRefundsItDidNotRequest() throws Exception {
        Long booking = confirmed(asha, 1, 1);

        deliver(refundFailure("pi_" + sessionOf(booking))).andExpect(status().isNoContent());
        deliver(refundFailure("pi_foreign")).andExpect(status().isNoContent());

        assertThat(statusOf(booking) + " " + paymentStatusOf(booking)).isEqualTo("CONFIRMED CONFIRMED");
        verify(paymentGateway, never()).refund(any());
    }

    @Test
    void protectsBookingsOfOtherUsers() throws Exception {
        Long booking = confirmed(asha, 1, 1);

        cancel(ravi, booking).andExpect(status().isForbidden());
        cancel(manager, booking).andExpect(status().isForbidden());
        cancel(asha, 999_999L).andExpect(status().isNotFound());
        mockMvc.perform(post("/bookings/" + booking + "/cancel")).andExpect(status().isUnauthorized());

        assertThat(statusOf(booking)).isEqualTo("CONFIRMED");
    }

    private ResultActions cancel(Long userId, Long bookingId) throws Exception {
        return callAs(userId, POST, "/bookings/" + bookingId + "/cancel");
    }

    private String refundFailure(String paymentIntent) {
        return """
                {"id": "evt_2", "object": "event", "type": "refund.failed",
                 "data": {"object": {"id": "re_1", "object": "refund", "status": "failed", "payment_intent": "%s"}}}"""
                .formatted(paymentIntent);
    }
}
