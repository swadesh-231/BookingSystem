package com.controller.booking;

import com.dto.booking.BookingRequest;
import com.dto.booking.BookingResponse;
import com.dto.booking.BookingStatusResponse;
import com.dto.payment.PaymentInitResponse;
import com.security.AuthenticatedUser;
import com.service.BookingService;
import com.service.CancellationService;
import com.service.PaymentService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.Set;

@RestController
@RequestMapping("/bookings")
@RequiredArgsConstructor
public class BookingController {

    private final BookingService bookingService;
    private final PaymentService paymentService;
    private final CancellationService cancellationService;

    @PostMapping("/init")
    public BookingResponse reserve(@AuthenticationPrincipal AuthenticatedUser user,
                                   @Valid @RequestBody BookingRequest request) {
        return bookingService.reserve(user.id(), request);
    }

    @PostMapping("/{bookingId}/addGuests")
    public BookingResponse addGuests(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable Long bookingId,
                                     @RequestBody @NotEmpty Set<@NotNull @Positive Long> guestIds) {
        return bookingService.addGuests(user.id(), bookingId, guestIds);
    }

    @PostMapping("/{bookingId}/payments")
    public PaymentInitResponse startPayment(@AuthenticationPrincipal AuthenticatedUser user,
                                            @PathVariable Long bookingId) {
        return paymentService.startPayment(user.id(), bookingId);
    }

    @PostMapping("/{bookingId}/cancel")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void cancel(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable Long bookingId) {
        cancellationService.cancel(user.id(), bookingId);
    }

    @GetMapping("/{bookingId}/status")
    public BookingStatusResponse getStatus(@AuthenticationPrincipal AuthenticatedUser user,
                                           @PathVariable Long bookingId) {
        return bookingService.getStatus(user.id(), bookingId);
    }
}
