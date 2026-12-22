package com.integration.payment;

import com.exception.InvalidWebhookException;
import com.stripe.exception.EventDataObjectDeserializationException;
import com.stripe.exception.SignatureVerificationException;
import com.stripe.model.Event;
import com.stripe.model.Refund;
import com.stripe.model.StripeObject;
import com.stripe.model.checkout.Session;
import com.stripe.net.Webhook;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.util.Optional;

@Slf4j
@Component
public class StripeWebhookReader {

    private static final String UNPAID = "unpaid";

    private final String secret;
    private final Clock clock;

    public StripeWebhookReader(@Value("${security.stripe.webhook.secret}") String secret, Clock clock) {
        this.secret = secret;
        this.clock = clock;
    }

    public Optional<PaymentEvent> read(String payload, String signature) {
        verify(payload, signature);
        Event event = Webhook.constructEventWithoutVerification(payload);
        return switch (event.getType()) {
            case "checkout.session.completed", "checkout.session.async_payment_succeeded" ->
                    Optional.of((Session) objectOf(event))
                            .filter(session -> !UNPAID.equals(session.getPaymentStatus()))
                            .map(session -> toCheckoutEvent(session, true));
            case "checkout.session.expired", "checkout.session.async_payment_failed" ->
                    Optional.of(toCheckoutEvent((Session) objectOf(event), false));
            case "refund.failed" ->
                    Optional.of(new RefundFailedEvent(((Refund) objectOf(event)).getPaymentIntent()));
            default -> {
                log.info("Ignoring Stripe event of type {}", event.getType());
                yield Optional.empty();
            }
        };
    }

    private void verify(String payload, String signature) {
        if (signature == null) {
            throw new InvalidWebhookException("Webhook signature is missing");
        }
        try {
            Webhook.Signature.verifyHeader(payload, signature, secret, Webhook.DEFAULT_TOLERANCE, clock);
        } catch (SignatureVerificationException exception) {
            throw new InvalidWebhookException("Webhook signature is invalid");
        }
    }

    private StripeObject objectOf(Event event) {
        try {
            return event.getDataObjectDeserializer().deserializeUnsafe();
        } catch (EventDataObjectDeserializationException exception) {
            throw new IllegalStateException("Cannot read Stripe event " + event.getId(), exception);
        }
    }

    private CheckoutEvent toCheckoutEvent(Session session, boolean paid) {
        return new CheckoutEvent(paid, session.getId(), session.getClientReferenceId(), session.getPaymentIntent());
    }
}
