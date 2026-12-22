package com.service.impl;

import com.dto.room.RoomRequest;
import com.dto.room.RoomResponse;
import com.entity.Hotel;
import com.entity.Room;
import com.exception.ConflictException;
import com.exception.ResourceNotFoundException;
import com.mapper.RoomMapper;
import com.repository.InventoryRepository;
import com.repository.RoomRepository;
import com.service.RoomService;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;

@Service
@RequiredArgsConstructor
public class RoomServiceImpl implements RoomService {

    private final RoomRepository roomRepository;
    private final InventoryRepository inventoryRepository;
    private final HotelOwnership hotelOwnership;
    private final InventoryHorizon inventoryHorizon;
    private final HotelPrices hotelPrices;
    private final RoomMapper roomMapper;
    private final Clock clock;

    @Override
    @Transactional
    public RoomResponse createRoom(Long userId, Long hotelId, RoomRequest request) {
        Hotel hotel = hotelOwnership.findAndLock(userId, hotelId);
        Room room = roomRepository.save(roomMapper.toEntity(request, hotel));
        inventoryHorizon.extend(hotelId);
        return roomMapper.toResponse(room);
    }

    @Override
    @Transactional(readOnly = true)
    public List<RoomResponse> getRooms(Long userId, Long hotelId) {
        hotelOwnership.find(userId, hotelId);
        return roomRepository.findByHotelIdOrderById(hotelId).stream().map(roomMapper::toResponse).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public RoomResponse getRoom(Long userId, Long hotelId, Long roomId) {
        hotelOwnership.find(userId, hotelId);
        return roomMapper.toResponse(findRoom(hotelId, roomId));
    }

    @Override
    @Transactional
    public RoomResponse updateRoom(Long userId, Long hotelId, Long roomId, RoomRequest request) {
        hotelOwnership.findAndLock(userId, hotelId);
        Room room = findRoom(hotelId, roomId);
        roomMapper.update(request, room);
        applyTotalCount(room);
        hotelPrices.refresh(hotelId);
        return roomMapper.toResponse(room);
    }

    @Override
    @Transactional
    public void deleteRoom(Long userId, Long hotelId, Long roomId) {
        hotelOwnership.findAndLock(userId, hotelId);
        findRoom(hotelId, roomId);
        try {
            inventoryRepository.deleteByRoom(roomId);
            roomRepository.deleteRoom(roomId);
        } catch (DataIntegrityViolationException exception) {
            throw new ConflictException("Room has bookings");
        }
        hotelPrices.refresh(hotelId);
    }

    private void applyTotalCount(Room room) {
        try {
            inventoryRepository.updateTotalCount(room.getId(), LocalDate.now(clock), room.getTotalCount());
        } catch (DataIntegrityViolationException exception) {
            throw new ConflictException("More rooms are already booked");
        }
    }

    private Room findRoom(Long hotelId, Long roomId) {
        return roomRepository.findByIdAndHotelId(roomId, hotelId)
                .orElseThrow(() -> new ResourceNotFoundException("Room not found"));
    }
}
