package com.mapper;

import com.dto.inventory.InventoryResponse;
import com.entity.Inventory;
import org.mapstruct.Mapper;
import org.mapstruct.MappingConstants;

@Mapper(componentModel = MappingConstants.ComponentModel.SPRING)
public interface InventoryMapper {

    InventoryResponse toResponse(Inventory inventory);
}
