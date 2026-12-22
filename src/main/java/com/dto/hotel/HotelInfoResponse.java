package com.dto.hotel;

import com.dto.room.RoomPriceResponse;

import java.util.List;

public record HotelInfoResponse(HotelResponse hotel, List<RoomPriceResponse> rooms) {
}
