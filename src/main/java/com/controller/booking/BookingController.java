package com.controller.booking;

import com.dto.booking.BookingRequest;
import com.dto.booking.BookingResponse;
import com.dto.booking.BookingStatusResponse;
import com.dto.payment.PaymentInitResponse;
import com.security.user.CurrentUser;
import com.service.BookingService;
import com.service.CancellationService;
import com.service.PaymentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Set;

@RestController
@RequestMapping("/bookings")
@RequiredArgsConstructor
public class BookingController {

    private final BookingService bookingService;
    private final PaymentService paymentService;
    private final CancellationService cancellationService;
    private final CurrentUser currentUser;

    @PostMapping("/init")
    @Operation(summary = "Reserve rooms", tags = "Booking Flow")
    public ResponseEntity<BookingResponse> reserve(@Valid @RequestBody BookingRequest request) {
        return ResponseEntity.ok(bookingService.reserve(currentUser.id(), request));
    }

    @PostMapping("/{bookingId}/addGuests")
    @Operation(summary = "Add guests to a booking", tags = "Booking Flow")
    public ResponseEntity<BookingResponse> addGuests(@PathVariable Long bookingId,
                                                     @RequestBody @NotEmpty Set<@NotNull @Positive Long> guestIds) {
        return ResponseEntity.ok(bookingService.addGuests(currentUser.id(), bookingId, guestIds));
    }

    @PostMapping("/{bookingId}/payments")
    @Operation(summary = "Start the payment of a booking", tags = "Booking Flow")
    public ResponseEntity<PaymentInitResponse> startPayment(@PathVariable Long bookingId) {
        return ResponseEntity.ok(paymentService.startPayment(currentUser.id(), bookingId));
    }

    @PostMapping("/{bookingId}/cancel")
    @Operation(summary = "Cancel a booking", tags = "Booking Flow")
    @ApiResponse(responseCode = "204")
    public ResponseEntity<Void> cancel(@PathVariable Long bookingId) {
        cancellationService.cancel(currentUser.id(), bookingId);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{bookingId}/status")
    @Operation(summary = "Get the status of a booking", tags = "Booking Flow")
    public ResponseEntity<BookingStatusResponse> getStatus(@PathVariable Long bookingId) {
        return ResponseEntity.ok(bookingService.getStatus(currentUser.id(), bookingId));
    }
}
