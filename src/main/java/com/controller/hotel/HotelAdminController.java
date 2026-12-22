package com.controller.hotel;

import com.dto.booking.BookingResponse;
import com.dto.hotel.HotelReportRequest;
import com.dto.hotel.HotelReportResponse;
import com.dto.hotel.HotelRequest;
import com.dto.hotel.HotelResponse;
import com.security.user.CurrentUser;
import com.service.HotelService;
import com.service.ReportService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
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
    @ResponseStatus(HttpStatus.CREATED)
    public HotelResponse createHotel(@Valid @RequestBody HotelRequest request) {
        return hotelService.createHotel(currentUser.id(), request);
    }

    @GetMapping
    public List<HotelResponse> getHotels() {
        return hotelService.getHotels(currentUser.id());
    }

    @GetMapping("/{hotelId}")
    public HotelResponse getHotel(@PathVariable Long hotelId) {
        return hotelService.getHotel(currentUser.id(), hotelId);
    }

    @PutMapping("/{hotelId}")
    public HotelResponse updateHotel(@PathVariable Long hotelId, @Valid @RequestBody HotelRequest request) {
        return hotelService.updateHotel(currentUser.id(), hotelId, request);
    }

    @PatchMapping("/{hotelId}/activate")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void activateHotel(@PathVariable Long hotelId) {
        hotelService.activateHotel(currentUser.id(), hotelId);
    }

    @GetMapping("/{hotelId}/bookings")
    public List<BookingResponse> getBookings(@PathVariable Long hotelId) {
        return reportService.getBookings(currentUser.id(), hotelId);
    }

    @GetMapping("/{hotelId}/reports")
    public HotelReportResponse getReport(@PathVariable Long hotelId, @Valid HotelReportRequest request) {
        return reportService.getReport(currentUser.id(), hotelId, request);
    }

    @DeleteMapping("/{hotelId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteHotel(@PathVariable Long hotelId) {
        hotelService.deleteHotel(currentUser.id(), hotelId);
    }
}
