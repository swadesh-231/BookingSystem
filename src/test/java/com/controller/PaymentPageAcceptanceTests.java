package com.controller;

import com.PaymentFixture;
import com.exception.PaymentGatewayException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

import java.time.Duration;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.springframework.http.HttpMethod.POST;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class PaymentPageAcceptanceTests extends PaymentFixture {

    private static final String CHECKOUT_LINK = "href=\"https://checkout.stripe.com/c/";
    private static final String AUTO_REFRESH = "http-equiv=\"refresh\"";

    @BeforeEach
    void stripeAccepts() {
        acceptSessions();
    }

    @Test
    void showsBookingAndCheckoutLinkWhileThePaymentIsAwaited() throws Exception {
        Long booking = awaitingPayment(asha, 3, 2);

        page(booking)
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.TEXT_HTML))
                .andExpect(content().string(containsString("Waiting for your payment")))
                .andExpect(content().string(containsString("Sea View")))
                .andExpect(content().string(containsString("2026-04-01")))
                .andExpect(content().string(containsString("2026-04-04")))
                .andExpect(content().string(containsString("6,000.00 INR")))
                .andExpect(content().string(containsString(CHECKOUT_LINK)))
                .andExpect(content().string(containsString(AUTO_REFRESH)))
                .andExpect(content().string(not(containsString("asha@example.com"))))
                .andExpect(content().string(not(containsString("Meera"))));
    }

    @Test
    void confirmsOnlyThroughTheWebhook() throws Exception {
        Long booking = awaitingPayment(asha, 1, 1);

        page(booking).andExpect(status().isOk());
        assertThat(statusOf(booking)).isEqualTo("PAYMENTS_PENDING");
        assertThat(paymentStatusOf(booking)).isEqualTo("PENDING");

        deliver("checkout.session.completed", sessionOf(booking), "paid").andExpect(status().isNoContent());

        page(booking)
                .andExpect(content().string(containsString("Booking confirmed")))
                .andExpect(content().string(not(containsString(CHECKOUT_LINK))))
                .andExpect(content().string(not(containsString(AUTO_REFRESH))));
    }

    @Test
    void offersNoCheckoutLinkOnceTheHoldIsOver() throws Exception {
        Long booking = awaitingPayment(asha, 1, 1);
        clock.advance(Duration.ofMinutes(32));

        page(booking)
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Checkout time is over")))
                .andExpect(content().string(not(containsString(CHECKOUT_LINK))));
    }

    @Test
    void showsAnExpiredCheckoutAsNotPaid() throws Exception {
        Long booking = awaitingPayment(asha, 1, 1);
        deliver("checkout.session.expired", sessionOf(booking), "unpaid").andExpect(status().isNoContent());

        page(booking)
                .andExpect(content().string(containsString("Payment not completed")))
                .andExpect(content().string(not(containsString(CHECKOUT_LINK))))
                .andExpect(content().string(not(containsString(AUTO_REFRESH))));
    }

    @Test
    void showsARefundThatIsStillRunning() throws Exception {
        Long booking = confirmed(asha, 1, 1);
        doThrow(new PaymentGatewayException("Stripe call failed", null)).when(paymentGateway).refund(any());
        callAs(asha, POST, "/bookings/" + booking + "/cancel").andExpect(status().isNoContent());

        page(booking).andExpect(content().string(containsString("Refund in progress")));
    }

    @Test
    void showsACompletedRefund() throws Exception {
        Long booking = confirmed(asha, 1, 1);
        callAs(asha, POST, "/bookings/" + booking + "/cancel").andExpect(status().isNoContent());

        page(booking).andExpect(content().string(containsString("Payment refunded")));
    }

    @Test
    void escapesTheHotelName() throws Exception {
        Long booking = awaitingPayment(asha, 1, 1);
        jdbc.update("update hotels set name = '<script>x()</script>' where id = ?", hotel);

        page(booking)
                .andExpect(content().string(containsString("&lt;script&gt;")))
                .andExpect(content().string(not(containsString("<script>"))));
    }

    @Test
    void answersNotFoundForAnUnknownReference() throws Exception {
        mockMvc.perform(get("/payments/" + UUID.randomUUID() + "/status")).andExpect(status().isNotFound());
    }

    @Test
    void rejectsAReferenceThatIsNotAUuid() throws Exception {
        mockMvc.perform(get("/payments/1/status")).andExpect(status().isBadRequest());
    }

    @Test
    void isOpenForReadingOnly() throws Exception {
        mockMvc.perform(post("/payments/" + UUID.randomUUID() + "/status")).andExpect(status().isUnauthorized());
    }

    private ResultActions page(Long bookingId) throws Exception {
        UUID reference = jdbc.queryForObject("select reference from payments where booking_id = ?", UUID.class, bookingId);
        return mockMvc.perform(get("/payments/" + reference + "/status"));
    }
}
