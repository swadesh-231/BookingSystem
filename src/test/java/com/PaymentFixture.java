package com;

import com.service.payment.CheckoutSession;
import com.stripe.net.Webhook;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.when;
import static org.springframework.http.HttpMethod.POST;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

public abstract class PaymentFixture extends BookingFixture {

    private static final String WEBHOOK_SECRET = "whsec_dummy";

    private final AtomicInteger sessions = new AtomicInteger();

    protected void acceptSessions() {
        when(paymentGateway.createSession(any())).thenAnswer(call -> {
            expectNoTransaction();
            int number = sessions.incrementAndGet();
            return new CheckoutSession("cs_" + number, "https://checkout.stripe.com/c/" + "x".repeat(300) + number);
        });
        doAnswer(call -> {
            expectNoTransaction();
            return null;
        }).when(paymentGateway).refund(any(), any());
    }

    protected ResultActions pay(Long userId, Long bookingId) throws Exception {
        return callAs(userId, POST, "/bookings/" + bookingId + "/payments");
    }

    protected Long awaitingPayment(Long userId, int nights, int roomsCount) throws Exception {
        Long booking = withGuests(userId, nights, roomsCount);
        pay(userId, booking).andExpect(status().isOk());
        return booking;
    }

    protected Long confirmed(Long userId, int nights, int roomsCount) throws Exception {
        Long booking = awaitingPayment(userId, nights, roomsCount);
        deliver("checkout.session.completed", sessionOf(booking), "paid").andExpect(status().isNoContent());
        assertThat(statusOf(booking)).isEqualTo("CONFIRMED");
        return booking;
    }

    protected String sessionOf(Long bookingId) {
        return jdbc.queryForObject("select provider_order_id from payments where booking_id = ? order by id desc limit 1",
                String.class, bookingId);
    }

    protected String paymentStatusOf(Long bookingId) {
        return jdbc.queryForObject("select string_agg(status, ',' order by id) from payments where booking_id = ?",
                String.class, bookingId);
    }

    protected ResultActions deliver(String type, String sessionId, String paymentStatus) throws Exception {
        return deliver(event(type, sessionId, null, paymentStatus));
    }

    protected ResultActions deliver(String payload) throws Exception {
        return deliver(payload, signature(payload, WEBHOOK_SECRET));
    }

    protected ResultActions deliver(String payload, String signature) throws Exception {
        var request = post("/webhook/payment").contentType(MediaType.APPLICATION_JSON).content(payload);
        if (signature != null) {
            request.header("Stripe-Signature", signature);
        }
        return mockMvc.perform(request);
    }

    protected String signature(String payload, String secret) throws Exception {
        long time = clock.instant().getEpochSecond();
        return "t=" + time + ",v1=" + Webhook.Util.computeHmacSha256(secret, time + "." + payload);
    }

    protected String event(String type, String sessionId, String clientReferenceId, String paymentStatus) {
        return """
                {"id": "evt_1", "object": "event", "api_version": "2024-01-01", "type": "%s",
                 "data": {"object": {"id": "%s", "object": "checkout.session", "client_reference_id": %s,
                                     "payment_status": "%s", "payment_intent": "pi_%s",
                                     "customer_details": {"name": "Zoë"}}}}"""
                .formatted(type, sessionId, clientReferenceId == null ? null : "\"" + clientReferenceId + "\"",
                        paymentStatus, sessionId);
    }

    private void expectNoTransaction() {
        assertThat(TransactionSynchronizationManager.isActualTransactionActive()).as("inside a transaction").isFalse();
    }
}
