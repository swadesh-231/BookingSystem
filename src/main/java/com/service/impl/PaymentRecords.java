package com.service.impl;

import com.dto.payment.PaymentPageResponse;
import com.entity.Booking;
import com.entity.Payment;
import com.entity.enums.BookingStatus;
import com.entity.enums.PaymentProvider;
import com.entity.enums.PaymentStatus;
import com.exception.ConflictException;
import com.exception.ResourceNotFoundException;
import com.integration.payment.CheckoutRequest;
import com.integration.payment.CheckoutSession;
import com.repository.BookingRepository;
import com.repository.PaymentRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;

@Component
@Transactional
public class PaymentRecords {

    private static final Duration SESSION_LIFETIME = Duration.ofMinutes(31);
    private static final Duration HOLD_AFTER_REFUSAL = Duration.ofMinutes(10);

    private final BookingRepository bookingRepository;
    private final PaymentRepository paymentRepository;
    private final BookingOwnership bookingOwnership;
    private final StayUnits stayUnits;
    private final Clock clock;
    private final String currency;

    public PaymentRecords(BookingRepository bookingRepository, PaymentRepository paymentRepository,
                          BookingOwnership bookingOwnership, StayUnits stayUnits, Clock clock,
                          @Value("${app.payment.currency}") String currency) {
        this.bookingRepository = bookingRepository;
        this.paymentRepository = paymentRepository;
        this.bookingOwnership = bookingOwnership;
        this.stayUnits = stayUnits;
        this.clock = clock;
        this.currency = currency;
    }

    public PendingPayment begin(Long userId, Long bookingId) {
        Booking booking = bookingOwnership.findAndLock(userId, bookingId);
        if (booking.isHoldOver(clock.instant())) {
            throw new ConflictException("The reservation has expired");
        }
        return switch (booking.getBookingStatus()) {
            case GUESTS_ADDED -> toPendingPayment(createPayment(booking));
            case PAYMENTS_PENDING -> toPendingPayment(findPending(bookingId).orElseThrow());
            default -> throw new ConflictException("The booking cannot be paid in its current state");
        };
    }

    @Transactional(readOnly = true)
    public PaymentPageResponse readPage(UUID reference) {
        Payment payment = paymentRepository.findByReference(reference)
                .orElseThrow(() -> new ResourceNotFoundException("Payment not found"));
        Booking booking = payment.getBooking();
        boolean payable = isAwaited(payment) && !booking.isHoldOver(clock.instant());
        return new PaymentPageResponse(payment.getStatus(), booking.getHotel().getName(), booking.getCheckInDate(),
                booking.getCheckOutDate(), booking.getRoomsCount(), payment.getAmount(),
                payment.getCurrency().toUpperCase(Locale.ROOT), payable ? payment.getCheckoutUrl() : null);
    }

    @Transactional(readOnly = true)
    public Optional<PendingPayment> findPendingPayment(Long bookingId) {
        return findPending(bookingId).map(this::toPendingPayment);
    }

    public void storeSession(Long paymentId, CheckoutSession session) {
        Payment payment = lockWithBooking(paymentId);
        if (!isAwaited(payment)) {
            throw new ConflictException("The booking cannot be paid anymore");
        }
        payment.setProviderOrderId(session.id());
        payment.setCheckoutUrl(session.url());
    }

    public void refuse(Long paymentId) {
        Payment payment = lockWithBooking(paymentId);
        Booking booking = payment.getBooking();
        if (isAwaited(payment)) {
            Instant holdEnd = clock.instant().plus(HOLD_AFTER_REFUSAL);
            payment.setStatus(PaymentStatus.CANCELLED);
            booking.setBookingStatus(BookingStatus.GUESTS_ADDED);
            booking.setExpiresAt(holdEnd.isBefore(booking.getExpiresAt()) ? holdEnd : booking.getExpiresAt());
        }
    }

    public void release(Long paymentId) {
        Payment payment = lockWithBooking(paymentId);
        if (isAwaited(payment)) {
            payment.setStatus(PaymentStatus.CANCELLED);
            payment.getBooking().setBookingStatus(BookingStatus.EXPIRED);
            stayUnits.releaseReserved(payment.getBooking());
        }
    }

    public PaymentStatus confirm(Long paymentId, String sessionId, String providerPaymentId) {
        Payment payment = lockWithBooking(paymentId);
        if (isAwaited(payment)) {
            payment.setStatus(PaymentStatus.CONFIRMED);
            payment.getBooking().setBookingStatus(BookingStatus.CONFIRMED);
            stayUnits.confirm(payment.getBooking());
        } else if (payment.getStatus() == PaymentStatus.PENDING || payment.getStatus() == PaymentStatus.CANCELLED) {
            payment.setStatus(PaymentStatus.REFUND_PENDING);
        }
        payment.setProviderOrderId(sessionId);
        payment.setProviderPaymentId(providerPaymentId);
        return payment.getStatus();
    }

    public Long cancelBooking(Long userId, Long bookingId) {
        Booking booking = bookingOwnership.findAndLock(userId, bookingId);
        if (booking.getBookingStatus() != BookingStatus.CONFIRMED) {
            throw new ConflictException("Only confirmed bookings can be cancelled");
        }
        if (!LocalDate.now(clock).isBefore(booking.getCheckInDate())) {
            throw new ConflictException("Bookings can only be cancelled before the check-in date");
        }
        Payment payment = paymentRepository
                .findFirstByBookingIdAndStatusOrderByIdDesc(bookingId, PaymentStatus.CONFIRMED).orElseThrow();
        payment.setStatus(PaymentStatus.REFUND_PENDING);
        booking.setBookingStatus(BookingStatus.CANCELLED);
        stayUnits.releaseBooked(booking);
        return payment.getId();
    }

    @Transactional(readOnly = true)
    public Optional<String> findPaymentToRefund(Long paymentId) {
        return paymentRepository.findById(paymentId)
                .filter(payment -> payment.getStatus() == PaymentStatus.REFUND_PENDING)
                .map(Payment::getProviderPaymentId);
    }

    public void markRefunded(Long paymentId) {
        lockWithBooking(paymentId).setStatus(PaymentStatus.REFUNDED);
    }

    public void reopenRefund(Long paymentId) {
        Payment payment = lockWithBooking(paymentId);
        if (payment.getStatus() == PaymentStatus.REFUNDED) {
            payment.setStatus(PaymentStatus.REFUND_PENDING);
        }
    }

    private Payment createPayment(Booking booking) {
        booking.setBookingStatus(BookingStatus.PAYMENTS_PENDING);
        booking.setExpiresAt(clock.instant().plus(SESSION_LIFETIME));
        return paymentRepository.save(Payment.builder()
                .booking(booking)
                .provider(PaymentProvider.STRIPE)
                .status(PaymentStatus.PENDING)
                .amount(booking.getAmount())
                .currency(currency)
                .build());
    }

    private Optional<Payment> findPending(Long bookingId) {
        return paymentRepository.findFirstByBookingIdAndStatusOrderByIdDesc(bookingId, PaymentStatus.PENDING);
    }

    private Payment lockWithBooking(Long paymentId) {
        Long bookingId = paymentRepository.findBookingId(paymentId)
                .orElseThrow(() -> new ResourceNotFoundException("Payment not found"));
        bookingRepository.findAndLockById(bookingId);
        return paymentRepository.findById(paymentId).orElseThrow();
    }

    private boolean isAwaited(Payment payment) {
        return payment.getStatus() == PaymentStatus.PENDING
                && payment.getBooking().getBookingStatus() == BookingStatus.PAYMENTS_PENDING;
    }

    private PendingPayment toPendingPayment(Payment payment) {
        Booking booking = payment.getBooking();
        String description = "%s to %s, %d rooms".formatted(
                booking.getCheckInDate(), booking.getCheckOutDate(), booking.getRoomsCount());
        CheckoutRequest request = new CheckoutRequest(payment.getId(), payment.getReference(), booking.getId(),
                payment.getAmount(), payment.getCurrency(), description, booking.getUser().getEmail(), booking.getExpiresAt());
        CheckoutSession session = payment.getProviderOrderId() == null
                ? null : new CheckoutSession(payment.getProviderOrderId(), payment.getCheckoutUrl());
        return new PendingPayment(request, Optional.ofNullable(session));
    }
}
