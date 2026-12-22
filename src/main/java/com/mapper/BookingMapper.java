package com.mapper;

import com.dto.booking.BookingResponse;
import com.dto.guest.GuestResponse;
import com.entity.Booking;
import com.entity.Guest;
import org.mapstruct.Mapper;
import org.mapstruct.MappingConstants;

import java.util.Comparator;
import java.util.List;
import java.util.Set;

@Mapper(componentModel = MappingConstants.ComponentModel.SPRING)
public interface BookingMapper {

    BookingResponse toResponse(Booking booking);

    GuestResponse toResponse(Guest guest);

    default List<GuestResponse> toResponses(Set<Guest> guests) {
        return guests.stream().sorted(Comparator.comparing(Guest::getId)).map(this::toResponse).toList();
    }
}
