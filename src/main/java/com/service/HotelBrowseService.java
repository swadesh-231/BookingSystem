package com.service;

import com.dto.PageResponse;
import com.dto.hotel.HotelInfoRequest;
import com.dto.hotel.HotelInfoResponse;
import com.dto.hotel.HotelSearchRequest;
import com.dto.hotel.HotelSearchResponse;

public interface HotelBrowseService {

    PageResponse<HotelSearchResponse> searchHotels(HotelSearchRequest request);

    HotelInfoResponse getHotelInfo(Long hotelId, HotelInfoRequest request);
}
