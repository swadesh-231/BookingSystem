package com.service;

import com.dto.room.RoomRequest;
import com.dto.room.RoomResponse;

import java.util.List;

public interface RoomService {

    RoomResponse createRoom(Long userId, Long hotelId, RoomRequest request);

    List<RoomResponse> getRooms(Long userId, Long hotelId);

    RoomResponse getRoom(Long userId, Long hotelId, Long roomId);

    RoomResponse updateRoom(Long userId, Long hotelId, Long roomId, RoomRequest request);

    void deleteRoom(Long userId, Long hotelId, Long roomId);
}
