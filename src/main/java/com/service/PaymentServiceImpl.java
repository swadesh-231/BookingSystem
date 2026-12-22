package com.service;

import com.dto.payment.PaymentInitResponse;
import com.entity.enums.PaymentProvider;
import com.entity.enums.PaymentStatus;
import com.exception.PaymentGatewayException;
import com.exception.PaymentRefusedException;
import com.repository.PaymentRepository;
import com.service.payment.CheckoutEvent;
import com.service.payment.CheckoutSession;
import com.service.payment.PaymentGateway;
import com.service.payment.PaymentRecords;
import com.service.payment.PendingPayment;
import com.service.payment.StripeWebhookReader;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Slf4j
@Service
@RequiredArgsConstructor
public class PaymentServiceImpl implements PaymentService {

    private final PaymentRecords paymentRecords;
    private final PaymentRepository paymentRepository;
    private final PaymentGateway paymentGateway;
    private final StripeWebhookReader webhookReader;

    @Override
    public PaymentInitResponse startPayment(Long userId, Long bookingId) {
        PendingPayment pending = paymentRecords.begin(userId, bookingId);
        try {
            return new PaymentInitResponse(openSession(pending).url());
        } catch (PaymentRefusedException exception) {
            paymentRecords.refuse(pending.request().paymentId());
            throw exception;
        }
    }

    @Override
    public void handleWebhook(String payload, String signature) {
        webhookReader.read(payload, signature).ifPresent(event -> findPaymentId(event).ifPresentOrElse(
                paymentId -> apply(event, paymentId),
                () -> log.warn("No payment belongs to checkout session {}", event.sessionId())));
    }

    @Override
    public void expirePayment(Long bookingId) {
        paymentRecords.findPendingPayment(bookingId)
                .filter(this::closeSession)
                .ifPresent(pending -> paymentRecords.release(pending.request().paymentId()));
    }

    @Override
    public void refund(Long paymentId) {
        paymentRecords.findPaymentToRefund(paymentId).ifPresent(providerPaymentId -> {
            paymentGateway.refund(paymentId, providerPaymentId);
            paymentRecords.markRefunded(paymentId);
        });
    }

    private CheckoutSession openSession(PendingPayment pending) {
        return pending.session().orElseGet(() -> {
            CheckoutSession session = paymentGateway.createSession(pending.request());
            paymentRecords.storeSession(pending.request().paymentId(), session);
            return session;
        });
    }

    private boolean closeSession(PendingPayment pending) {
        try {
            return paymentGateway.expireSession(openSession(pending).id());
        } catch (PaymentRefusedException exception) {
            return true;
        }
    }

    private void apply(CheckoutEvent event, Long paymentId) {
        if (!event.paid()) {
            paymentRecords.release(paymentId);
            return;
        }
        PaymentStatus status = paymentRecords.confirm(paymentId, event.sessionId(), event.providerPaymentId());
        if (status == PaymentStatus.REFUND_PENDING) {
            refundOrLeaveToJob(paymentId);
        }
    }

    private void refundOrLeaveToJob(Long paymentId) {
        try {
            refund(paymentId);
        } catch (PaymentGatewayException exception) {
            log.warn("Refund of payment {} will be retried", paymentId, exception);
        }
    }

    private Optional<Long> findPaymentId(CheckoutEvent event) {
        return paymentRepository.findIdBySession(PaymentProvider.STRIPE, event.sessionId())
                .or(() -> parseReference(event.reference()).filter(paymentRepository::existsById));
    }

    private Optional<Long> parseReference(String reference) {
        try {
            return Optional.ofNullable(reference).map(Long::valueOf);
        } catch (NumberFormatException exception) {
            return Optional.empty();
        }
    }
}
