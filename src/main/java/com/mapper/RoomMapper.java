package com.mapper;

import com.dto.room.RoomPriceResponse;
import com.dto.room.RoomRequest;
import com.dto.room.RoomResponse;
import com.entity.Hotel;
import com.entity.Room;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingConstants;
import org.mapstruct.MappingTarget;
import org.mapstruct.NullValueMappingStrategy;

import java.math.BigDecimal;

@Mapper(componentModel = MappingConstants.ComponentModel.SPRING,
        nullValueIterableMappingStrategy = NullValueMappingStrategy.RETURN_DEFAULT)
public interface RoomMapper {

    RoomResponse toResponse(Room room);

    RoomPriceResponse toPriceResponse(Room room, BigDecimal price);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    @Mapping(target = "photos", source = "request.photos")
    @Mapping(target = "amenities", source = "request.amenities")
    @Mapping(target = "hotel", source = "hotel")
    Room toEntity(RoomRequest request, Hotel hotel);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "hotel", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    void update(RoomRequest request, @MappingTarget Room room);
}
