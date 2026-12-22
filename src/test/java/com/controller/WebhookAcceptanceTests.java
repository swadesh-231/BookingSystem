package com.controller;

import com.PaymentFixture;
import com.exception.PaymentGatewayException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.RepeatedTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.Duration;
import java.util.Collections;
import java.util.concurrent.Callable;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class WebhookAcceptanceTests extends PaymentFixture {

    @BeforeEach
    void stripeAccepts() {
        acceptSessions();
    }

    @ParameterizedTest
    @ValueSource(strings = {"checkout.session.completed", "checkout.session.async_payment_succeeded"})
    void confirmsPaidBooking(String type) throws Exception {
        Long booking = awaitingPayment(asha, 2, 2);

        deliver(type, sessionOf(booking), "paid").andExpect(status().isNoContent());

        assertThat(statusOf(booking)).isEqualTo("CONFIRMED");
        assertThat(paymentStatusOf(booking)).isEqualTo("CONFIRMED");
        assertThat(jdbc.queryForObject("select provider_payment_id from payments", String.class))
                .isEqualTo("pi_" + sessionOf(booking));
        assertThat(counts()).containsExactly("2026-04-01 reserved 0 booked 2", "2026-04-02 reserved 0 booked 2");
        expectCountsToMatchBookings();
    }

    @Test
    void confirmsClosedDates() throws Exception {
        Long booking = awaitingPayment(asha, 2, 5);
        jdbc.update("update inventory set closed = true where date = '2026-04-01'");

        deliver("checkout.session.completed", sessionOf(booking), "paid").andExpect(status().isNoContent());

        assertThat(statusOf(booking)).isEqualTo("CONFIRMED");
        expectCountsToMatchBookings();
    }

    @RepeatedTest(3)
    void movesUnitsOnceWhenEventsRepeat() throws Exception {
        Long booking = awaitingPayment(asha, 1, 1);
        CyclicBarrier start = new CyclicBarrier(4);
        Callable<Integer> delivery = () -> {
            start.await();
            return deliver("checkout.session.completed", sessionOf(booking), "paid").andReturn().getResponse().getStatus();
        };

        try (var executor = Executors.newFixedThreadPool(4)) {
            assertThat(executor.invokeAll(Collections.nCopies(4, delivery))).extracting(Future::get).containsOnly(204);
        }

        assertThat(counts()).containsExactly("2026-04-01 reserved 0 booked 1");
        assertThat(paymentStatusOf(booking)).isEqualTo("CONFIRMED");
        verify(paymentGateway, never()).refund(any());
    }

    @Test
    void waitsForDelayedPayments() throws Exception {
        Long booking = awaitingPayment(asha, 1, 1);

        deliver("checkout.session.completed", sessionOf(booking), "unpaid").andExpect(status().isNoContent());
        assertThat(statusOf(booking)).isEqualTo("PAYMENTS_PENDING");

        deliver("checkout.session.async_payment_succeeded", sessionOf(booking), "paid").andExpect(status().isNoContent());
        assertThat(statusOf(booking)).isEqualTo("CONFIRMED");
    }

    @ParameterizedTest
    @ValueSource(strings = {"checkout.session.expired", "checkout.session.async_payment_failed"})
    void releasesRoomsWhenPaymentCannotHappenAnymore(String type) throws Exception {
        Long booking = awaitingPayment(asha, 2, 1);

        deliver(type, sessionOf(booking), "unpaid").andExpect(status().isNoContent());
        deliver(type, sessionOf(booking), "unpaid").andExpect(status().isNoContent());

        assertThat(statusOf(booking)).isEqualTo("EXPIRED");
        assertThat(paymentStatusOf(booking)).isEqualTo("CANCELLED");
        assertThat(counts()).isEmpty();
    }

    @Test
    void ignoresLateExpiryOfPaidSession() throws Exception {
        Long booking = confirmed(asha, 1, 1);

        deliver("checkout.session.expired", sessionOf(booking), "unpaid").andExpect(status().isNoContent());

        assertThat(statusOf(booking)).isEqualTo("CONFIRMED");
        expectCountsToMatchBookings();
    }

    @Test
    void refundsPaymentForExpiredBooking() throws Exception {
        Long booking = awaitingPayment(asha, 1, 1);
        String session = sessionOf(booking);
        deliver("checkout.session.expired", session, "unpaid");

        deliver("checkout.session.completed", session, "paid").andExpect(status().isNoContent());
        deliver("checkout.session.completed", session, "paid").andExpect(status().isNoContent());

        assertThat(statusOf(booking)).isEqualTo("EXPIRED");
        assertThat(paymentStatusOf(booking)).isEqualTo("REFUNDED");
        assertThat(counts()).isEmpty();
        verify(paymentGateway, times(1)).refund("pi_" + session);
    }

    @Test
    void acceptsEventEvenWhenTheRefundFails() throws Exception {
        Long booking = awaitingPayment(asha, 1, 1);
        deliver("checkout.session.expired", sessionOf(booking), "unpaid");
        doThrow(new PaymentGatewayException("down", null)).when(paymentGateway).refund(any());

        deliver("checkout.session.completed", sessionOf(booking), "paid").andExpect(status().isNoContent());

        assertThat(paymentStatusOf(booking)).isEqualTo("REFUND_PENDING");
    }

    @Test
    void findsPaymentByReferenceWhenTheSessionWasNotStored() throws Exception {
        Long booking = awaitingPayment(asha, 1, 1);
        jdbc.update("update payments set provider_order_id = null, checkout_url = null");

        deliver(event("checkout.session.completed", "cs_lost", reference(booking), "paid"))
                .andExpect(status().isNoContent());

        assertThat(statusOf(booking)).isEqualTo("CONFIRMED");
        assertThat(sessionOf(booking)).isEqualTo("cs_lost");
    }

    @ParameterizedTest
    @ValueSource(strings = {"999999", "not-a-reference", "5d0f3a52-4f0b-4a55-9d0e-1c1f0b1f2a3b"})
    void ignoresSessionsOfOtherSystems(String reference) throws Exception {
        Long booking = awaitingPayment(asha, 1, 1);

        deliver(event("checkout.session.completed", "cs_foreign", reference, "paid")).andExpect(status().isNoContent());

        assertThat(statusOf(booking)).isEqualTo("PAYMENTS_PENDING");
    }

    @Test
    void doesNotTakePaymentOfAnotherDatabaseWithTheSameNumber() throws Exception {
        Long booking = awaitingPayment(asha, 1, 1);

        deliver(event("checkout.session.completed", "cs_foreign", paymentId(booking).toString(), "paid"))
                .andExpect(status().isNoContent());

        assertThat(statusOf(booking)).isEqualTo("PAYMENTS_PENDING");
        assertThat(sessionOf(booking)).isNotEqualTo("cs_foreign");
    }

    @Test
    void ignoresOtherEventTypes() throws Exception {
        deliver("""
                {"id": "evt_1", "object": "event", "type": "customer.created",
                 "data": {"object": {"id": "cus_1", "object": "customer"}}}""").andExpect(status().isNoContent());
    }

    @Test
    void refusesForgedMissingAndStaleSignatures() throws Exception {
        Long booking = awaitingPayment(asha, 1, 1);
        String payload = event("checkout.session.completed", sessionOf(booking), null, "paid");
        String valid = signature(payload, "whsec_dummy");

        deliver(payload, signature(payload, "whsec_other"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.status").value("BAD_REQUEST"));
        deliver(payload, null).andExpect(status().isBadRequest());
        deliver(payload, "").andExpect(status().isBadRequest());
        deliver(payload, "garbage").andExpect(status().isBadRequest());
        deliver(payload.replace("\"paid\"", "\"paid \""), valid).andExpect(status().isBadRequest());
        deliver("not json", signature("not json", "whsec_other")).andExpect(status().isBadRequest());
        clock.advance(Duration.ofMinutes(6));
        deliver(payload, valid).andExpect(status().isBadRequest());

        assertThat(statusOf(booking)).isEqualTo("PAYMENTS_PENDING");
    }

    @Test
    void asksStripeToRetryAnEventThatCannotBeRead() throws Exception {
        deliver("""
                {"id": "evt_1", "object": "event", "type": "checkout.session.completed", "data": {}}""")
                .andExpect(status().is5xxServerError());
    }

    @Test
    void confirmsPaymentThatArrivesJustAfterTheHold() throws Exception {
        Long booking = awaitingPayment(asha, 1, 1);
        clock.advance(Duration.ofMinutes(32));

        deliver("checkout.session.completed", sessionOf(booking), "paid").andExpect(status().isNoContent());

        assertThat(statusOf(booking)).isEqualTo("CONFIRMED");
    }

    private String reference(Long bookingId) {
        return jdbc.queryForObject("select reference::text from payments where booking_id = ?", String.class, bookingId);
    }

    private Long paymentId(Long bookingId) {
        return jdbc.queryForObject("select id from payments where booking_id = ?", Long.class, bookingId);
    }
}
