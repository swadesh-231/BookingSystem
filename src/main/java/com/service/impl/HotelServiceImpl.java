package com.service.impl;

import com.dto.hotel.HotelRequest;
import com.dto.hotel.HotelResponse;
import com.entity.Hotel;
import com.exception.ConflictException;
import com.mapper.HotelMapper;
import com.repository.HotelMinPriceRepository;
import com.repository.HotelRepository;
import com.repository.InventoryRepository;
import com.repository.RoomRepository;
import com.repository.UserRepository;
import com.service.HotelService;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class HotelServiceImpl implements HotelService {

    private final HotelRepository hotelRepository;
    private final RoomRepository roomRepository;
    private final InventoryRepository inventoryRepository;
    private final HotelMinPriceRepository minPriceRepository;
    private final UserRepository userRepository;
    private final HotelOwnership hotelOwnership;
    private final InventoryHorizon inventoryHorizon;
    private final HotelMapper hotelMapper;

    @Override
    @Transactional
    public HotelResponse createHotel(Long userId, HotelRequest request) {
        Hotel hotel = hotelMapper.toEntity(request, userRepository.getReferenceById(userId));
        return hotelMapper.toResponse(hotelRepository.save(hotel));
    }

    @Override
    @Transactional(readOnly = true)
    public List<HotelResponse> getHotels(Long userId) {
        return hotelRepository.findByOwnerIdOrderById(userId).stream().map(hotelMapper::toResponse).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public HotelResponse getHotel(Long userId, Long hotelId) {
        return hotelMapper.toResponse(hotelOwnership.find(userId, hotelId));
    }

    @Override
    @Transactional
    public HotelResponse updateHotel(Long userId, Long hotelId, HotelRequest request) {
        Hotel hotel = hotelOwnership.findAndLock(userId, hotelId);
        boolean cityChanged = !hotel.getCity().equals(request.city());
        hotelMapper.update(request, hotel);
        if (cityChanged) {
            inventoryRepository.updateCity(hotelId, request.city());
        }
        return hotelMapper.toResponse(hotel);
    }

    @Override
    @Transactional
    public void activateHotel(Long userId, Long hotelId) {
        Hotel hotel = hotelOwnership.findAndLock(userId, hotelId);
        if (!hotel.getActive()) {
            hotel.setActive(true);
            inventoryHorizon.extend(hotelId);
        }
    }

    @Override
    @Transactional
    public void deleteHotel(Long userId, Long hotelId) {
        hotelOwnership.findAndLock(userId, hotelId);
        try {
            minPriceRepository.deleteByHotel(hotelId);
            inventoryRepository.deleteByHotel(hotelId);
            roomRepository.deleteByHotel(hotelId);
            hotelRepository.deleteHotel(hotelId);
        } catch (DataIntegrityViolationException exception) {
            throw new ConflictException("Hotel has bookings");
        }
    }
}
