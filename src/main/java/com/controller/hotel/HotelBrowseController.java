package com.controller.hotel;

import com.dto.PageResponse;
import com.dto.hotel.HotelInfoRequest;
import com.dto.hotel.HotelInfoResponse;
import com.dto.hotel.HotelSearchRequest;
import com.dto.hotel.HotelSearchResponse;
import com.service.HotelBrowseService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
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
    public PageResponse<HotelSearchResponse> searchHotels(@Valid HotelSearchRequest request) {
        return hotelBrowseService.searchHotels(request);
    }

    @GetMapping("/{hotelId}/info")
    public HotelInfoResponse getHotelInfo(@PathVariable Long hotelId, @Valid HotelInfoRequest request) {
        return hotelBrowseService.getHotelInfo(hotelId, request);
    }
}
