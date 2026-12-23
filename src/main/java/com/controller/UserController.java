package com.controller;

import com.dto.booking.BookingResponse;
import com.dto.user.ProfileUpdateRequest;
import com.dto.user.UserResponse;
import com.security.user.CurrentUser;
import com.service.BookingService;
import com.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/users")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;
    private final BookingService bookingService;
    private final CurrentUser currentUser;

    @GetMapping("/profile")
    @Operation(summary = "Get my profile", tags = "Profile")
    @PreAuthorize("hasAuthority('PROFILE_READ')")
    public ResponseEntity<UserResponse> getProfile() {
        return ResponseEntity.ok(userService.getProfile(currentUser.id()));
    }

    @PatchMapping("/profile")
    @Operation(summary = "Update my profile", tags = "Profile")
    @PreAuthorize("hasAuthority('PROFILE_WRITE')")
    @ApiResponse(responseCode = "204")
    public ResponseEntity<Void> updateProfile(@Valid @RequestBody ProfileUpdateRequest request) {
        userService.updateProfile(currentUser.id(), request);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/myBookings")
    @Operation(summary = "Get all my bookings", tags = "Profile")
    @PreAuthorize("hasAuthority('BOOKING_READ')")
    public ResponseEntity<List<BookingResponse>> getBookings() {
        return ResponseEntity.ok(bookingService.getBookings(currentUser.id()));
    }

    @PostMapping("/hotel-manager")
    @Operation(summary = "Become a hotel manager", tags = "Profile")
    @PreAuthorize("hasAuthority('PROFILE_WRITE')")
    @ApiResponse(responseCode = "204")
    public ResponseEntity<Void> becomeHotelManager() {
        userService.becomeHotelManager(currentUser.id());
        return ResponseEntity.noContent().build();
    }
}
