package com.integration.payment;

import com.exception.PaymentGatewayException;
import com.exception.PaymentRefusedException;
import com.stripe.StripeClient;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.io.IOException;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

class StripePaymentGatewayTests {

    private static final Instant SESSION_END = Instant.ofEpochSecond(1_800_000_000L);
    private static final UUID REFERENCE = UUID.fromString("5d0f3a52-4f0b-4a55-9d0e-1c1f0b1f2a3b");
    private static final String NO_REFUNDS = "{\"object\": \"list\", \"data\": []}";

    private FakeStripe stripe;
    private PaymentGateway gateway;

    @BeforeEach
    void startFakeStripe() throws IOException {
        stripe = new FakeStripe();
        gateway = new StripePaymentGateway(StripeClient.builder().setApiKey("sk_test_dummy").setApiBase(stripe.url())
                .setMaxNetworkRetries(0).build(), "https://api.example/", "/api/v1");
    }

    @AfterEach
    void stopFakeStripe() {
        stripe.close();
    }

    @Test
    void createsCheckoutSession() {
        stripe.answer(200, session("open", "unpaid"));

        CheckoutSession session = gateway.createSession(request("6000.30", "inr"));

        assertThat(session).isEqualTo(new CheckoutSession("cs_1", "https://checkout.stripe.com/c/cs_1"));
        FakeStripe.Call call = stripe.calls().getFirst();
        assertThat(call.request()).isEqualTo("POST /v1/checkout/sessions");
        assertThat(call.idempotencyKey()).isEqualTo("checkout-" + REFERENCE);
        assertThat(call.body().split("&")).contains(
                "mode=payment",
                "client_reference_id=" + REFERENCE,
                "expires_at=1800000000",
                "customer_email=asha@example.com",
                "success_url=https://api.example/api/v1/payments/" + REFERENCE + "/status",
                "cancel_url=https://api.example/api/v1/payments/" + REFERENCE + "/status",
                "line_items[0][quantity]=1",
                "line_items[0][price_data][currency]=inr",
                "line_items[0][price_data][unit_amount]=600030",
                "line_items[0][price_data][product_data][name]=Hotel stay");
        assertThat(call.body()).doesNotContain("payment_method_types");
    }

    @ParameterizedTest
    @CsvSource({"0.50, inr, 50", "19999999.99, inr, 1999999999", "1000.00, jpy, 1000"})
    void sendsAmountInSmallestUnit(String amount, String currency, String expected) {
        stripe.answer(200, session("open", "unpaid"));

        gateway.createSession(request(amount, currency));

        assertThat(stripe.calls().getFirst().body()).contains("[unit_amount]=" + expected + "&");
    }

    @ParameterizedTest
    @ValueSource(ints = {400, 401, 402, 403, 429})
    void reportsRefusalWhenNothingWasCreated(int status) {
        stripe.answer(status, "{\"error\": {\"type\": \"invalid_request_error\", \"message\": \"secret detail\"}}");

        assertThatExceptionOfType(PaymentRefusedException.class)
                .isThrownBy(() -> gateway.createSession(request("1", "inr")));
    }

    @ParameterizedTest
    @CsvSource({"409, invalid_request_error", "400, idempotency_error", "500, api_error", "503, api_error"})
    void reportsUnknownOutcomeWithoutCallingItRefused(int status, String type) {
        stripe.answer(status, "{\"error\": {\"type\": \"" + type + "\", \"message\": \"busy\"}}");

        assertThatExceptionOfType(PaymentGatewayException.class)
                .isThrownBy(() -> gateway.createSession(request("1", "inr")))
                .isNotInstanceOf(PaymentRefusedException.class);
    }

    @Test
    void reportsUnknownOutcomeWhenStripeIsUnreachable() {
        stripe.close();

        assertThatExceptionOfType(PaymentGatewayException.class)
                .isThrownBy(() -> gateway.createSession(request("1", "inr")))
                .isNotInstanceOf(PaymentRefusedException.class);
    }

    @Test
    void expiresOpenSession() {
        stripe.answer(200, session("expired", "unpaid"));

        assertThat(gateway.expireSession("cs_1")).isTrue();

        assertThat(stripe.calls()).extracting(FakeStripe.Call::request)
                .containsExactly("POST /v1/checkout/sessions/cs_1/expire");
    }

    @ParameterizedTest
    @CsvSource({"complete, false", "expired, true"})
    void looksUpSessionThatCannotBeExpired(String state, boolean expired) {
        stripe.answer(400, "{\"error\": {\"type\": \"invalid_request_error\", \"message\": \"not open\"}}")
                .answer(200, session(state, "unpaid"));

        assertThat(gateway.expireSession("cs_1")).isEqualTo(expired);

        assertThat(stripe.calls()).extracting(FakeStripe.Call::request)
                .containsExactly("POST /v1/checkout/sessions/cs_1/expire", "GET /v1/checkout/sessions/cs_1");
    }

    @Test
    void refundsWholePayment() {
        stripe.answer(200, NO_REFUNDS).answer(200, refund("succeeded"));

        gateway.refund("pi_1");

        assertThat(stripe.calls()).extracting(FakeStripe.Call::request)
                .containsExactly("GET /v1/refunds?payment_intent=pi_1", "POST /v1/refunds");
        assertThat(stripe.calls().get(1).body()).isEqualTo("payment_intent=pi_1");
        assertThat(stripe.calls().get(1).idempotencyKey()).isEqualTo("refund-pi_1-0");
    }

    @ParameterizedTest
    @ValueSource(strings = {"succeeded", "pending", "requires_action"})
    void doesNotRefundTwice(String state) {
        stripe.answer(200, "{\"object\": \"list\", \"data\": [" + refund(state) + "]}");

        gateway.refund("pi_1");

        assertThat(stripe.calls()).hasSize(1);
    }

    @Test
    void triesAgainWithNewKeyAfterFailedRefund() {
        stripe.answer(200, "{\"object\": \"list\", \"data\": [" + refund("failed") + "]}").answer(200, refund("pending"));

        gateway.refund("pi_1");

        assertThat(stripe.calls().get(1).idempotencyKey()).isEqualTo("refund-pi_1-1");
    }

    @ParameterizedTest
    @CsvSource({"200, failed", "200, canceled", "500, failed"})
    void reportsRefundThatDidNotSucceed(int status, String state) {
        stripe.answer(200, NO_REFUNDS).answer(status, status == 200 ? refund(state) : "{\"error\": {\"type\": \"api_error\"}}");

        assertThatExceptionOfType(PaymentGatewayException.class).isThrownBy(() -> gateway.refund("pi_1"));
    }

    private CheckoutRequest request(String amount, String currency) {
        return new CheckoutRequest(7L, REFERENCE, 12L, new BigDecimal(amount), currency, "2026-04-01 to 2026-04-03, 2 rooms",
                "asha@example.com", SESSION_END);
    }

    private String session(String status, String paymentStatus) {
        return """
                {"id": "cs_1", "object": "checkout.session", "url": "https://checkout.stripe.com/c/cs_1",
                 "status": "%s", "payment_status": "%s"}""".formatted(status, paymentStatus);
    }

    private String refund(String status) {
        return "{\"id\": \"re_1\", \"object\": \"refund\", \"status\": \"" + status + "\"}";
    }
}
