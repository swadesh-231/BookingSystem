package com.service.impl;

import com.dto.inventory.InventoryResponse;
import com.dto.inventory.InventoryUpdateRequest;
import com.exception.ResourceNotFoundException;
import com.mapper.InventoryMapper;
import com.repository.InventoryRepository;
import com.repository.RoomRepository;
import com.service.InventoryService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class InventoryServiceImpl implements InventoryService {

    private final InventoryRepository inventoryRepository;
    private final RoomRepository roomRepository;
    private final HotelOwnership hotelOwnership;
    private final HotelPrices hotelPrices;
    private final InventoryMapper inventoryMapper;

    @Override
    @Transactional(readOnly = true)
    public List<InventoryResponse> getInventory(Long userId, Long roomId) {
        hotelOwnership.find(userId, findHotelId(roomId));
        return inventoryRepository.findByRoomIdOrderByDate(roomId).stream().map(inventoryMapper::toResponse).toList();
    }

    @Override
    @Transactional
    public void updateInventory(Long userId, Long roomId, InventoryUpdateRequest request) {
        Long hotelId = findHotelId(roomId);
        hotelOwnership.findAndLock(userId, hotelId);
        int updatedRows = inventoryRepository.updateRange(
                roomId, request.startDate(), request.endDate(), request.surgeFactor(), request.closed());
        if (updatedRows == 0) {
            throw new ResourceNotFoundException("The room has no inventory in this date range");
        }
        hotelPrices.refresh(hotelId);
    }

    private Long findHotelId(Long roomId) {
        return roomRepository.findHotelId(roomId)
                .orElseThrow(() -> new ResourceNotFoundException("Room not found"));
    }
}
