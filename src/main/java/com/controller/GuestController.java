package com.controller;

import com.dto.guest.GuestRequest;
import com.dto.guest.GuestResponse;
import com.security.user.CurrentUser;
import com.service.GuestService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/users/guests")
@RequiredArgsConstructor
public class GuestController {

    private final GuestService guestService;
    private final CurrentUser currentUser;

    @GetMapping
    @Operation(summary = "Get all my guests", tags = "Booking Guests")
    @PreAuthorize("hasAuthority('GUEST_READ')")
    public ResponseEntity<List<GuestResponse>> getGuests() {
        return ResponseEntity.ok(guestService.getGuests(currentUser.id()));
    }

    @PostMapping
    @Operation(summary = "Add a guest to my list", tags = "Booking Guests")
    @PreAuthorize("hasAuthority('GUEST_WRITE')")
    @ApiResponse(responseCode = "201", useReturnTypeSchema = true)
    public ResponseEntity<GuestResponse> addGuest(@Valid @RequestBody GuestRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(guestService.addGuest(currentUser.id(), request));
    }

    @PutMapping("/{guestId}")
    @Operation(summary = "Update a guest", tags = "Booking Guests")
    @PreAuthorize("hasAuthority('GUEST_WRITE')")
    @ApiResponse(responseCode = "204")
    public ResponseEntity<Void> updateGuest(@PathVariable Long guestId, @Valid @RequestBody GuestRequest request) {
        guestService.updateGuest(currentUser.id(), guestId, request);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/{guestId}")
    @Operation(summary = "Remove a guest", tags = "Booking Guests")
    @PreAuthorize("hasAuthority('GUEST_WRITE')")
    @ApiResponse(responseCode = "204")
    public ResponseEntity<Void> deleteGuest(@PathVariable Long guestId) {
        guestService.deleteGuest(currentUser.id(), guestId);
        return ResponseEntity.noContent().build();
    }
}
