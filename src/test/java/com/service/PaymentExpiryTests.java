package com.service;

import com.PaymentFixture;
import com.exception.PaymentGatewayException;
import com.exception.PaymentRefusedException;
import com.service.payment.CheckoutSession;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.RepeatedTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.Duration;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class PaymentExpiryTests extends PaymentFixture {

    @Autowired
    private BookingExpiryJob job;

    @BeforeEach
    void stripeAccepts() {
        acceptSessions();
    }

    @Test
    void closesSessionBeforeReleasingRooms() throws Exception {
        Long booking = awaitingPayment(asha, 2, 1);
        when(paymentGateway.expireSession(sessionOf(booking))).thenAnswer(call -> {
            assertThat(statusOf(booking)).isEqualTo("PAYMENTS_PENDING");
            return true;
        });

        clock.advance(Duration.ofMinutes(30));
        job.expireBookings();
        verify(paymentGateway, never()).expireSession(any());

        clock.advance(Duration.ofMinutes(1));
        job.expireBookings();

        assertThat(statusOf(booking)).isEqualTo("EXPIRED");
        assertThat(paymentStatusOf(booking)).isEqualTo("CANCELLED");
        assertThat(counts()).isEmpty();
    }

    @Test
    void leavesCompletedSessionToTheWebhook() throws Exception {
        Long booking = awaitingPayment(asha, 1, 1);
        when(paymentGateway.expireSession(any())).thenReturn(false);
        clock.advance(Duration.ofMinutes(31));

        job.expireBookings();

        assertThat(statusOf(booking)).isEqualTo("PAYMENTS_PENDING");
        expectCountsToMatchBookings();
    }

    @Test
    void keepsRoomsWhileStripeCannotBeReached() throws Exception {
        Long booking = awaitingPayment(asha, 1, 1);
        Long unpaid = reserved(ravi, 1, 1);
        when(paymentGateway.expireSession(any())).thenThrow(new PaymentGatewayException("down", null)).thenReturn(true);
        clock.advance(Duration.ofMinutes(31));

        job.expireBookings();
        assertThat(List.of(statusOf(booking), statusOf(unpaid))).containsExactly("PAYMENTS_PENDING", "EXPIRED");

        job.expireBookings();
        assertThat(statusOf(booking)).isEqualTo("EXPIRED");
    }

    @Test
    void looksForSessionWhoseCreationHadNoAnswer() throws Exception {
        Long booking = withGuests(asha, 1, 1);
        when(paymentGateway.createSession(any()))
                .thenThrow(new PaymentGatewayException("timeout", null))
                .thenReturn(new CheckoutSession("cs_found", "https://checkout.stripe.com/c/found"));
        when(paymentGateway.expireSession("cs_found")).thenReturn(true);
        pay(asha, booking).andExpect(status().isBadGateway());
        clock.advance(Duration.ofMinutes(31));

        job.expireBookings();

        verify(paymentGateway).expireSession("cs_found");
        assertThat(statusOf(booking)).isEqualTo("EXPIRED");
        assertThat(sessionOf(booking)).isEqualTo("cs_found");
    }

    @Test
    void releasesRoomsWhenNoSessionWasEverCreated() throws Exception {
        Long booking = withGuests(asha, 1, 1);
        when(paymentGateway.createSession(any()))
                .thenThrow(new PaymentGatewayException("timeout", null))
                .thenThrow(new PaymentRefusedException("expires_at is too early", null));
        pay(asha, booking).andExpect(status().isBadGateway());
        clock.advance(Duration.ofMinutes(31));

        job.expireBookings();

        verify(paymentGateway, never()).expireSession(any());
        assertThat(statusOf(booking)).isEqualTo("EXPIRED");
        assertThat(counts()).isEmpty();
    }

    @RepeatedTest(4)
    void eitherConfirmsOrExpiresAndRefunds() throws Exception {
        Long booking = awaitingPayment(asha, 2, 2);
        String session = sessionOf(booking);
        when(paymentGateway.expireSession(any())).thenReturn(true);
        clock.advance(Duration.ofMinutes(31));
        CyclicBarrier start = new CyclicBarrier(2);
        List<Callable<Integer>> calls = List.of(
                () -> {
                    start.await();
                    job.expireBookings();
                    return 204;
                },
                () -> {
                    start.await();
                    return deliver("checkout.session.completed", session, "paid").andReturn().getResponse().getStatus();
                });

        try (var executor = Executors.newFixedThreadPool(2)) {
            assertThat(executor.invokeAll(calls)).extracting(Future::get).containsOnly(204);
        }

        assertThat(statusOf(booking) + " " + paymentStatusOf(booking)).isIn("CONFIRMED CONFIRMED", "EXPIRED REFUNDED");
        expectCountsToMatchBookings();
    }
}
