package com.controller;

import com.dto.booking.BookingResponse;
import com.dto.hotel.HotelReportRequest;
import com.dto.hotel.HotelReportResponse;
import com.dto.hotel.HotelRequest;
import com.dto.hotel.HotelResponse;
import com.security.user.CurrentUser;
import com.service.HotelService;
import com.service.ReportService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/admin/hotels")
@RequiredArgsConstructor
public class HotelAdminController {

    private final HotelService hotelService;
    private final ReportService reportService;
    private final CurrentUser currentUser;

    @PostMapping
    @Operation(summary = "Create a new hotel", tags = "Admin Hotel")
    @PreAuthorize("hasAuthority('HOTEL_WRITE')")
    @ApiResponse(responseCode = "201", useReturnTypeSchema = true)
    public ResponseEntity<HotelResponse> createHotel(@Valid @RequestBody HotelRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(hotelService.createHotel(currentUser.id(), request));
    }

    @GetMapping
    @Operation(summary = "Get all my hotels", tags = "Admin Hotel")
    @PreAuthorize("hasAuthority('HOTEL_READ')")
    public ResponseEntity<List<HotelResponse>> getHotels() {
        return ResponseEntity.ok(hotelService.getHotels(currentUser.id()));
    }

    @GetMapping("/{hotelId}")
    @Operation(summary = "Get one of my hotels", tags = "Admin Hotel")
    @PreAuthorize("hasAuthority('HOTEL_READ')")
    public ResponseEntity<HotelResponse> getHotel(@PathVariable Long hotelId) {
        return ResponseEntity.ok(hotelService.getHotel(currentUser.id(), hotelId));
    }

    @PutMapping("/{hotelId}")
    @Operation(summary = "Update a hotel", tags = "Admin Hotel")
    @PreAuthorize("hasAuthority('HOTEL_WRITE')")
    public ResponseEntity<HotelResponse> updateHotel(@PathVariable Long hotelId,
                                                     @Valid @RequestBody HotelRequest request) {
        return ResponseEntity.ok(hotelService.updateHotel(currentUser.id(), hotelId, request));
    }

    @PatchMapping("/{hotelId}/activate")
    @Operation(summary = "Activate a hotel", tags = "Admin Hotel")
    @PreAuthorize("hasAuthority('HOTEL_WRITE')")
    @ApiResponse(responseCode = "204")
    public ResponseEntity<Void> activateHotel(@PathVariable Long hotelId) {
        hotelService.activateHotel(currentUser.id(), hotelId);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{hotelId}/bookings")
    @Operation(summary = "Get all bookings of a hotel", tags = "Admin Bookings")
    @PreAuthorize("hasAuthority('HOTEL_BOOKING_READ')")
    public ResponseEntity<List<BookingResponse>> getBookings(@PathVariable Long hotelId) {
        return ResponseEntity.ok(reportService.getBookings(currentUser.id(), hotelId));
    }

    @GetMapping("/{hotelId}/reports")
    @Operation(summary = "Get the revenue report of a hotel", tags = "Admin Bookings")
    @PreAuthorize("hasAuthority('REPORT_READ')")
    public ResponseEntity<HotelReportResponse> getReport(@PathVariable Long hotelId,
                                                         @Valid HotelReportRequest request) {
        return ResponseEntity.ok(reportService.getReport(currentUser.id(), hotelId, request));
    }

    @DeleteMapping("/{hotelId}")
    @Operation(summary = "Delete a hotel", tags = "Admin Hotel")
    @PreAuthorize("hasAuthority('HOTEL_WRITE')")
    @ApiResponse(responseCode = "204")
    public ResponseEntity<Void> deleteHotel(@PathVariable Long hotelId) {
        hotelService.deleteHotel(currentUser.id(), hotelId);
        return ResponseEntity.noContent().build();
    }
}
