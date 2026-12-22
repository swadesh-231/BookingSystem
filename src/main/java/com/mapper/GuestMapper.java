package com.mapper;

import com.dto.guest.GuestRequest;
import com.dto.guest.GuestResponse;
import com.entity.Guest;
import com.entity.User;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingConstants;
import org.mapstruct.MappingTarget;

@Mapper(componentModel = MappingConstants.ComponentModel.SPRING)
public interface GuestMapper {

    GuestResponse toResponse(Guest guest);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    @Mapping(target = "name", source = "request.name")
    @Mapping(target = "gender", source = "request.gender")
    @Mapping(target = "dateOfBirth", source = "request.dateOfBirth")
    @Mapping(target = "user", source = "owner")
    Guest toEntity(GuestRequest request, User owner);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "user", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    void update(GuestRequest request, @MappingTarget Guest guest);
}
