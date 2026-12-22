package com.controller;

import com.dto.hotel.HotelRequest;
import com.dto.hotel.HotelResponse;
import com.security.AuthenticatedUser;
import com.service.HotelService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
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

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public HotelResponse createHotel(@AuthenticationPrincipal AuthenticatedUser user,
                                     @Valid @RequestBody HotelRequest request) {
        return hotelService.createHotel(user.id(), request);
    }

    @GetMapping
    public List<HotelResponse> getHotels(@AuthenticationPrincipal AuthenticatedUser user) {
        return hotelService.getHotels(user.id());
    }

    @GetMapping("/{hotelId}")
    public HotelResponse getHotel(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable Long hotelId) {
        return hotelService.getHotel(user.id(), hotelId);
    }

    @PutMapping("/{hotelId}")
    public HotelResponse updateHotel(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable Long hotelId,
                                     @Valid @RequestBody HotelRequest request) {
        return hotelService.updateHotel(user.id(), hotelId, request);
    }

    @PatchMapping("/{hotelId}/activate")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void activateHotel(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable Long hotelId) {
        hotelService.activateHotel(user.id(), hotelId);
    }

    @DeleteMapping("/{hotelId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteHotel(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable Long hotelId) {
        hotelService.deleteHotel(user.id(), hotelId);
    }
}
