package com.mapper;

import com.dto.hotel.ContactInfoResponse;
import com.dto.hotel.HotelRequest;
import com.dto.hotel.HotelResponse;
import com.dto.hotel.HotelSearchResponse;
import com.entity.Hotel;
import com.entity.HotelContactInfo;
import com.entity.User;
import org.mapstruct.BeanMapping;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingConstants;
import org.mapstruct.MappingTarget;
import org.mapstruct.NullValueMappingStrategy;

import java.math.BigDecimal;

@Mapper(componentModel = MappingConstants.ComponentModel.SPRING,
        nullValueIterableMappingStrategy = NullValueMappingStrategy.RETURN_DEFAULT)
public interface HotelMapper {

    HotelResponse toResponse(Hotel hotel);

    HotelSearchResponse toSearchResponse(Hotel hotel, BigDecimal price);

    @BeanMapping(nullValueMappingStrategy = NullValueMappingStrategy.RETURN_DEFAULT)
    ContactInfoResponse toResponse(HotelContactInfo contactInfo);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "active", ignore = true)
    @Mapping(target = "rooms", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    @Mapping(target = "name", source = "request.name")
    @Mapping(target = "owner", source = "owner")
    Hotel toEntity(HotelRequest request, User owner);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "active", ignore = true)
    @Mapping(target = "owner", ignore = true)
    @Mapping(target = "rooms", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    void update(HotelRequest request, @MappingTarget Hotel hotel);
}
