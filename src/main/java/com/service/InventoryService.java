package com.service;

import com.dto.inventory.InventoryResponse;
import com.dto.inventory.InventoryUpdateRequest;

import java.util.List;

public interface InventoryService {

    List<InventoryResponse> getInventory(Long userId, Long roomId);

    void updateInventory(Long userId, Long roomId, InventoryUpdateRequest request);
}
