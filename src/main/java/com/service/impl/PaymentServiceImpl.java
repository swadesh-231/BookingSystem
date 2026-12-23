package com.service.impl;

import com.dto.payment.PaymentInitResponse;
import com.dto.payment.PaymentPageResponse;
import com.entity.enums.PaymentProvider;
import com.entity.enums.PaymentStatus;
import com.exception.PaymentRefusedException;
import com.integration.payment.CheckoutEvent;
import com.integration.payment.CheckoutSession;
import com.integration.payment.PaymentGateway;
import com.integration.payment.RefundFailedEvent;
import com.integration.payment.StripeWebhookReader;
import com.repository.PaymentRepository;
import com.service.PaymentService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.Optional;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class PaymentServiceImpl implements PaymentService {

    private final PaymentRecords paymentRecords;
    private final PaymentRepository paymentRepository;
    private final PaymentGateway paymentGateway;
    private final Refunds refunds;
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
    public PaymentPageResponse getPaymentPage(UUID reference) {
        return paymentRecords.readPage(reference);
    }

    @Override
    public void handleWebhook(String payload, String signature) {
        webhookReader.read(payload, signature).ifPresent(event -> {
            switch (event) {
                case CheckoutEvent checkout -> findPaymentId(checkout).ifPresentOrElse(
                        paymentId -> apply(checkout, paymentId),
                        () -> log.warn("No payment belongs to checkout session {}", checkout.sessionId()));
                case RefundFailedEvent failure ->
                        paymentRepository.findIdByProviderPayment(PaymentProvider.STRIPE, failure.providerPaymentId())
                                .ifPresent(paymentRecords::reopenRefund);
            }
        });
    }

    @Override
    public void expirePayment(Long bookingId) {
        paymentRecords.findPendingPayment(bookingId)
                .filter(this::closeSession)
                .ifPresent(pending -> paymentRecords.release(pending.request().paymentId()));
    }

    private CheckoutSession openSession(PendingPayment pending) {
        return pending.session().orElseGet(() -> {
            CheckoutSession session = paymentGateway.createSession(pending.request());
            paymentRecords.storeSession(pending.request().paymentId(), session);
            return session;
        });
    }

    private boolean closeSession(PendingPayment pending) {
        return pending.session().map(session -> paymentGateway.expireSession(session.id())).orElse(true);
    }

    private void apply(CheckoutEvent event, Long paymentId) {
        if (!event.paid()) {
            paymentRecords.release(paymentId);
            return;
        }
        PaymentStatus status = paymentRecords.confirm(paymentId, event.sessionId(), event.providerPaymentId());
        if (status == PaymentStatus.REFUND_PENDING) {
            refunds.refundOrLeaveToJob(paymentId);
        }
    }

    private Optional<Long> findPaymentId(CheckoutEvent event) {
        return paymentRepository.findIdBySession(PaymentProvider.STRIPE, event.sessionId())
                .or(() -> parseReference(event.reference()).flatMap(paymentRepository::findIdByReference));
    }

    private Optional<UUID> parseReference(String reference) {
        try {
            return Optional.ofNullable(reference).map(UUID::fromString);
        } catch (IllegalArgumentException exception) {
            return Optional.empty();
        }
    }
}
