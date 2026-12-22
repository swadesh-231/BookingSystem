package com.controller.hotel;

import com.dto.PageResponse;
import com.dto.hotel.HotelInfoRequest;
import com.dto.hotel.HotelInfoResponse;
import com.dto.hotel.HotelSearchRequest;
import com.dto.hotel.HotelSearchResponse;
import com.service.HotelBrowseService;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/hotels")
@RequiredArgsConstructor
public class HotelBrowseController {

    private final HotelBrowseService hotelBrowseService;

    @GetMapping("/search")
    @Operation(summary = "Search hotels", tags = "Browse Hotels")
    public ResponseEntity<PageResponse<HotelSearchResponse>> searchHotels(@Valid HotelSearchRequest request) {
        return ResponseEntity.ok(hotelBrowseService.searchHotels(request));
    }

    @GetMapping("/{hotelId}/info")
    @Operation(summary = "Get a hotel with its rooms and prices", tags = "Browse Hotels")
    public ResponseEntity<HotelInfoResponse> getHotelInfo(@PathVariable Long hotelId, @Valid HotelInfoRequest request) {
        return ResponseEntity.ok(hotelBrowseService.getHotelInfo(hotelId, request));
    }
}
