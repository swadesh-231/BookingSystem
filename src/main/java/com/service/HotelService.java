package com.service;

import com.dto.hotel.HotelRequest;
import com.dto.hotel.HotelResponse;

import java.util.List;

public interface HotelService {

    HotelResponse createHotel(Long userId, HotelRequest request);

    List<HotelResponse> getHotels(Long userId);

    HotelResponse getHotel(Long userId, Long hotelId);

    HotelResponse updateHotel(Long userId, Long hotelId, HotelRequest request);

    void activateHotel(Long userId, Long hotelId);

    void deleteHotel(Long userId, Long hotelId);
}
