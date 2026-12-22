package com.service;

import com.PaymentFixture;
import com.exception.PaymentGatewayException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class RefundRetryJobTests extends PaymentFixture {

    @Autowired
    private RefundRetryJob job;

    @BeforeEach
    void stripeAccepts() {
        acceptSessions();
    }

    @Test
    void completesRefundThatFailedBefore() throws Exception {
        Long booking = awaitingPayment(asha, 1, 1);
        String session = sessionOf(booking);
        deliver("checkout.session.expired", session, "unpaid");
        doThrow(new PaymentGatewayException("down", null)).when(paymentGateway).refund(any(), any());
        deliver("checkout.session.completed", session, "paid").andExpect(status().isNoContent());

        job.retryRefunds();
        assertThat(paymentStatusOf(booking)).isEqualTo("REFUND_PENDING");

        doNothing().when(paymentGateway).refund(any(), any());
        job.retryRefunds();
        assertThat(paymentStatusOf(booking)).isEqualTo("REFUNDED");

        clearInvocations(paymentGateway);
        job.retryRefunds();
        verify(paymentGateway, never()).refund(any(), any());
    }

    @Test
    void leavesOtherPaymentsAlone() throws Exception {
        confirmed(asha, 1, 1);
        awaitingPayment(ravi, 1, 1);

        job.retryRefunds();

        verify(paymentGateway, never()).refund(any(), any());
    }
}
