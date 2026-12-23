package com.integration.payment;

import com.exception.PaymentGatewayException;
import com.exception.PaymentRefusedException;
import com.stripe.StripeClient;
import com.stripe.exception.IdempotencyException;
import com.stripe.exception.InvalidRequestException;
import com.stripe.exception.StripeException;
import com.stripe.model.Refund;
import com.stripe.model.checkout.Session;
import com.stripe.net.RequestOptions;
import com.stripe.param.RefundCreateParams;
import com.stripe.param.RefundListParams;
import com.stripe.param.checkout.SessionCreateParams;
import com.stripe.service.checkout.SessionService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.util.Currency;
import java.util.List;
import java.util.Locale;
import java.util.Set;

@Component
public class StripePaymentGateway implements PaymentGateway {

    private static final String INTEGRATION = "booking_system_kqzvtmhx";
    private static final String PRODUCT_NAME = "Hotel stay";
    private static final String EXPIRED = "expired";
    private static final Set<String> UNSUCCESSFUL_REFUNDS = Set.of("failed", "canceled");
    private static final int CONFLICT = 409;

    private final StripeClient stripe;
    private final String statusPages;

    public StripePaymentGateway(StripeClient stripe, @Value("${app.base-url}") String baseUrl,
                                @Value("${server.servlet.context-path}") String contextPath) {
        this.stripe = stripe;
        this.statusPages = StringUtils.trimTrailingCharacter(baseUrl, '/') + contextPath + "/payments/";
    }

    @Override
    public CheckoutSession createSession(CheckoutRequest request) {
        try {
            Session session = sessions().create(sessionParams(request), idempotent("checkout-" + request.reference()));
            return new CheckoutSession(session.getId(), session.getUrl());
        } catch (StripeException exception) {
            throw isRefusal(exception)
                    ? new PaymentRefusedException("Stripe refused the checkout session", exception)
                    : failure(exception);
        }
    }

    @Override
    public boolean expireSession(String sessionId) {
        try {
            return isExpired(sessions().expire(sessionId));
        } catch (InvalidRequestException exception) {
            return isAlreadyExpired(sessionId);
        } catch (StripeException exception) {
            throw failure(exception);
        }
    }

    @Override
    public void refund(String providerPaymentId) {
        try {
            List<Refund> earlier = stripe.v1().refunds()
                    .list(RefundListParams.builder().setPaymentIntent(providerPaymentId).build()).getData();
            if (earlier.stream().allMatch(this::isUnsuccessful)) {
                createRefund(providerPaymentId, "refund-" + providerPaymentId + "-" + earlier.size());
            }
        } catch (StripeException exception) {
            throw failure(exception);
        }
    }

    private void createRefund(String providerPaymentId, String idempotencyKey) throws StripeException {
        Refund refund = stripe.v1().refunds().create(
                RefundCreateParams.builder().setPaymentIntent(providerPaymentId).build(), idempotent(idempotencyKey));
        if (isUnsuccessful(refund)) {
            throw new PaymentGatewayException("Stripe refund " + refund.getId() + " is " + refund.getStatus(), null);
        }
    }

    private SessionCreateParams sessionParams(CheckoutRequest request) {
        String returnUrl = statusPages + request.reference() + "/status";
        return SessionCreateParams.builder()
                .setMode(SessionCreateParams.Mode.PAYMENT)
                .setIntegrationIdentifier(INTEGRATION)
                .setClientReferenceId(request.reference().toString())
                .setCustomerEmail(request.customerEmail())
                .setExpiresAt(request.expiresAt().getEpochSecond())
                .setSuccessUrl(returnUrl)
                .setCancelUrl(returnUrl)
                .addLineItem(SessionCreateParams.LineItem.builder()
                        .setQuantity(1L)
                        .setPriceData(SessionCreateParams.LineItem.PriceData.builder()
                                .setCurrency(request.currency())
                                .setUnitAmount(toSmallestUnit(request.amount(), request.currency()))
                                .setProductData(SessionCreateParams.LineItem.PriceData.ProductData.builder()
                                        .setName(PRODUCT_NAME)
                                        .setDescription(request.description())
                                        .build())
                                .build())
                        .build())
                .build();
    }

    private long toSmallestUnit(BigDecimal amount, String currency) {
        int digits = Currency.getInstance(currency.toUpperCase(Locale.ROOT)).getDefaultFractionDigits();
        return amount.movePointRight(digits).longValueExact();
    }

    private boolean isAlreadyExpired(String sessionId) {
        try {
            return isExpired(sessions().retrieve(sessionId));
        } catch (StripeException exception) {
            throw failure(exception);
        }
    }

    private boolean isExpired(Session session) {
        return EXPIRED.equals(session.getStatus());
    }

    private boolean isUnsuccessful(Refund refund) {
        return UNSUCCESSFUL_REFUNDS.contains(refund.getStatus());
    }

    private boolean isRefusal(StripeException exception) {
        Integer status = exception.getStatusCode();
        return status != null && status >= 400 && status < 500 && status != CONFLICT
                && !(exception instanceof IdempotencyException);
    }

    private PaymentGatewayException failure(StripeException exception) {
        return new PaymentGatewayException("Stripe call failed", exception);
    }

    private SessionService sessions() {
        return stripe.v1().checkout().sessions();
    }

    private RequestOptions idempotent(String key) {
        return RequestOptions.builder().setIdempotencyKey(key).build();
    }
}
