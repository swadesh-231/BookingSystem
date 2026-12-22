package com.controller;

import com.PaymentFixture;
import com.entity.enums.BookingStatus;
import com.exception.PaymentGatewayException;
import com.exception.PaymentRefusedException;
import com.integration.payment.CheckoutRequest;
import com.integration.payment.CheckoutSession;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.ArgumentCaptor;

import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.Duration;
import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.startsWith;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class PaymentAcceptanceTests extends PaymentFixture {

    @BeforeEach
    void stripeAccepts() {
        acceptSessions();
    }

    @Test
    void startsPayment() throws Exception {
        Long booking = withGuests(asha, 3, 2);
        clock.advance(Duration.ofMinutes(5));

        pay(asha, booking)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.sessionUrl").value(startsWith("https://checkout.stripe.com/c/")));

        CheckoutRequest request = onlyRequest();
        assertThat(request.bookingId()).isEqualTo(booking);
        assertThat(request.amount()).isEqualByComparingTo("6000");
        assertThat(request.currency()).isEqualTo("inr");
        assertThat(request.customerEmail()).isEqualTo("asha@example.com");
        assertThat(request.description()).isEqualTo("2026-04-01 to 2026-04-04, 2 rooms");
        assertThat(request.expiresAt()).isEqualTo(clock.instant().plus(Duration.ofMinutes(31)));
        assertThat(statusOf(booking)).isEqualTo("PAYMENTS_PENDING");
        assertThat(expiresAt(booking)).isEqualTo(request.expiresAt());
        assertThat(jdbc.queryForMap("""
                select id, provider, status, amount, currency, provider_order_id from payments where booking_id = ?""", booking))
                .containsEntry("id", request.paymentId())
                .containsEntry("provider", "STRIPE")
                .containsEntry("status", "PENDING")
                .containsEntry("amount", new BigDecimal("6000.00"))
                .containsEntry("currency", "inr")
                .containsEntry("provider_order_id", sessionOf(booking));
    }

    @Test
    void returnsTheSameSessionWhenAskedAgain() throws Exception {
        Long booking = withGuests(asha, 1, 1);
        String first = pay(asha, booking).andReturn().getResponse().getContentAsString();
        Instant end = expiresAt(booking);
        clock.advance(Duration.ofMinutes(20));

        String second = pay(asha, booking).andExpect(status().isOk()).andReturn().getResponse().getContentAsString();

        assertThat(second.substring(second.indexOf("sessionUrl"))).isEqualTo(first.substring(first.indexOf("sessionUrl")));
        assertThat(expiresAt(booking)).isEqualTo(end);
        verify(paymentGateway, times(1)).createSession(any());
    }

    @Test
    void repeatsTheSameRequestWhenTheOutcomeWasUnknown() throws Exception {
        Long booking = withGuests(asha, 1, 1);
        when(paymentGateway.createSession(any()))
                .thenThrow(new PaymentGatewayException("timeout", null))
                .thenReturn(new CheckoutSession("cs_9", "https://checkout.stripe.com/c/9"));

        pay(asha, booking)
                .andExpect(status().isBadGateway())
                .andExpect(jsonPath("$.error.status").value("BAD_GATEWAY"))
                .andExpect(content().string(not(containsString("timeout"))));
        assertThat(statusOf(booking)).isEqualTo("PAYMENTS_PENDING");

        clock.advance(Duration.ofMinutes(1));
        pay(asha, booking).andExpect(status().isOk());

        List<CheckoutRequest> requests = requests(2);
        assertThat(requests.get(0)).isEqualTo(requests.get(1));
        assertThat(paymentStatusOf(booking)).isEqualTo("PENDING");
    }

    @Test
    void startsOverAfterStripeRefused() throws Exception {
        Long booking = withGuests(asha, 1, 1);
        when(paymentGateway.createSession(any()))
                .thenThrow(new PaymentRefusedException("amount too small", null))
                .thenReturn(new CheckoutSession("cs_9", "https://checkout.stripe.com/c/9"));

        pay(asha, booking).andExpect(status().isBadGateway());
        assertThat(statusOf(booking)).isEqualTo("GUESTS_ADDED");
        assertThat(paymentStatusOf(booking)).isEqualTo("CANCELLED");
        assertThat(expiresAt(booking)).isEqualTo(clock.instant().plus(Duration.ofMinutes(10)));

        pay(asha, booking).andExpect(status().isOk());
        List<CheckoutRequest> requests = requests(2);
        assertThat(requests.get(0).paymentId()).isNotEqualTo(requests.get(1).paymentId());
        assertThat(paymentStatusOf(booking)).isEqualTo("CANCELLED,PENDING");
        expectCountsToMatchBookings();
    }

    @ParameterizedTest
    @EnumSource(value = BookingStatus.class, names = {"RESERVED", "CONFIRMED", "CANCELLED", "EXPIRED"})
    void refusesPaymentInOtherStates(BookingStatus state) throws Exception {
        Long booking = createBooking(asha, room, state, CHECK_IN, CHECK_IN.plusDays(1), 1);

        pay(asha, booking).andExpect(status().isConflict());

        verify(paymentGateway, never()).createSession(any());
        assertThat(statusOf(booking)).isEqualTo(state.name());
    }

    @Test
    void refusesPaymentAfterTheHoldEnded() throws Exception {
        Long booking = withGuests(asha, 1, 1);
        clock.advance(Duration.ofMinutes(10));
        pay(asha, booking).andExpect(status().isConflict());

        Long pending = awaitingPayment(ravi, 1, 1);
        clock.advance(Duration.ofMinutes(31));
        pay(ravi, pending).andExpect(status().isConflict());
    }

    @Test
    void protectsBookingsOfOtherUsers() throws Exception {
        Long booking = withGuests(asha, 1, 1);

        pay(ravi, booking).andExpect(status().isForbidden());
        pay(asha, 999_999L).andExpect(status().isNotFound());
        mockMvc.perform(post("/bookings/" + booking + "/payments")).andExpect(status().isUnauthorized());

        verify(paymentGateway, never()).createSession(any());
    }

    private CheckoutRequest onlyRequest() {
        return requests(1).getFirst();
    }

    private List<CheckoutRequest> requests(int count) {
        ArgumentCaptor<CheckoutRequest> captor = ArgumentCaptor.forClass(CheckoutRequest.class);
        verify(paymentGateway, times(count)).createSession(captor.capture());
        return captor.getAllValues();
    }

    private Instant expiresAt(Long bookingId) {
        return jdbc.queryForObject("select expires_at from bookings where id = ?", Timestamp.class, bookingId)
                .toInstant();
    }
}
