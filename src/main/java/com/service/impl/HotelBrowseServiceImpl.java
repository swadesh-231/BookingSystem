package com.service.impl;

import com.dto.PageResponse;
import com.dto.hotel.HotelInfoRequest;
import com.dto.hotel.HotelInfoResponse;
import com.dto.hotel.HotelSearchRequest;
import com.dto.hotel.HotelSearchResponse;
import com.dto.room.RoomPriceResponse;
import com.entity.Hotel;
import com.exception.ResourceNotFoundException;
import com.mapper.HotelMapper;
import com.mapper.RoomMapper;
import com.repository.HotelRepository;
import com.repository.InventoryRepository;
import com.repository.RoomRepository;
import com.repository.projection.AveragePrice;
import com.service.HotelBrowseService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class HotelBrowseServiceImpl implements HotelBrowseService {

    private final HotelRepository hotelRepository;
    private final RoomRepository roomRepository;
    private final InventoryRepository inventoryRepository;
    private final HotelMapper hotelMapper;
    private final RoomMapper roomMapper;

    @Override
    public PageResponse<HotelSearchResponse> searchHotels(HotelSearchRequest request) {
        Page<AveragePrice> prices = hotelRepository.search(request.city(), request.checkInDate(),
                request.checkOutDate(), request.nights(), request.roomsCount(),
                PageRequest.of(request.page(), request.size()));
        Map<Long, Hotel> hotels = hotelRepository.findAllById(prices.map(AveragePrice::getId).getContent()).stream()
                .collect(Collectors.toMap(Hotel::getId, Function.identity()));
        return PageResponse.of(prices.map(
                price -> hotelMapper.toSearchResponse(hotels.get(price.getId()), price.getPrice())));
    }

    @Override
    public HotelInfoResponse getHotelInfo(Long hotelId, HotelInfoRequest request) {
        Hotel hotel = hotelRepository.findByIdAndActiveTrue(hotelId)
                .orElseThrow(() -> new ResourceNotFoundException("Hotel not found"));
        Map<Long, BigDecimal> prices = inventoryRepository.findPricesOfAvailableRooms(hotelId, request.checkInDate(),
                        request.checkOutDate(), request.nights(), request.roomsCount()).stream()
                .collect(Collectors.toMap(AveragePrice::getId, AveragePrice::getPrice));
        List<RoomPriceResponse> rooms = roomRepository.findByHotelIdOrderById(hotelId).stream()
                .map(room -> roomMapper.toPriceResponse(room, prices.get(room.getId())))
                .toList();
        return new HotelInfoResponse(hotelMapper.toResponse(hotel), rooms);
    }
}
