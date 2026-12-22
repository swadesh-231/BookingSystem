package com.service;

import com.dto.booking.BookingRequest;
import com.dto.booking.BookingResponse;
import com.dto.booking.BookingStatusResponse;
import com.entity.Booking;
import com.entity.Guest;
import com.entity.Inventory;
import com.entity.Room;
import com.entity.enums.BookingStatus;
import com.exception.ConflictException;
import com.exception.ResourceNotFoundException;
import com.mapper.BookingMapper;
import com.repository.BookingRepository;
import com.repository.GuestRepository;
import com.repository.InventoryRepository;
import com.repository.RoomRepository;
import com.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Duration;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class BookingServiceImpl implements BookingService {

    private static final Duration HOLD = Duration.ofMinutes(10);

    private final BookingRepository bookingRepository;
    private final RoomRepository roomRepository;
    private final InventoryRepository inventoryRepository;
    private final GuestRepository guestRepository;
    private final UserRepository userRepository;
    private final BookingOwnership bookingOwnership;
    private final BookingMapper bookingMapper;
    private final Clock clock;

    @Override
    @Transactional
    public BookingResponse reserve(Long userId, BookingRequest request) {
        Room room = roomRepository.findByIdAndHotelIdAndHotelActiveTrue(request.roomId(), request.hotelId())
                .orElseThrow(() -> new ResourceNotFoundException("Room not found in this hotel"));
        List<Inventory> nights = inventoryRepository.findAndLockNights(
                room.getId(), request.checkInDate(), request.checkOutDate());
        if (nights.size() != request.nights() || !nights.stream().allMatch(night -> hasSpace(night, request))) {
            throw new ConflictException("Not enough rooms are available");
        }
        inventoryRepository.reserve(room.getId(), request.checkInDate(), request.checkOutDate(), request.roomsCount());
        Booking booking = Booking.builder()
                .hotel(room.getHotel())
                .room(room)
                .user(userRepository.getReferenceById(userId))
                .roomsCount(request.roomsCount())
                .checkInDate(request.checkInDate())
                .checkOutDate(request.checkOutDate())
                .bookingStatus(BookingStatus.RESERVED)
                .amount(totalPrice(nights, request.roomsCount()))
                .expiresAt(clock.instant().plus(HOLD))
                .build();
        return bookingMapper.toResponse(bookingRepository.saveAndFlush(booking));
    }

    @Override
    @Transactional
    public BookingResponse addGuests(Long userId, Long bookingId, Set<Long> guestIds) {
        Booking booking = bookingOwnership.findAndLock(userId, bookingId);
        requireOpenReservation(booking);
        List<Guest> guests = findOwnGuests(userId, guestIds);
        int capacity = booking.getRoom().getCapacity() * booking.getRoomsCount();
        if (guests.size() > capacity) {
            throw new ConflictException("The booked rooms hold at most " + capacity + " guests");
        }
        booking.setGuests(new HashSet<>(guests));
        booking.setBookingStatus(BookingStatus.GUESTS_ADDED);
        return bookingMapper.toResponse(bookingRepository.saveAndFlush(booking));
    }

    @Override
    @Transactional(readOnly = true)
    public BookingStatusResponse getStatus(Long userId, Long bookingId) {
        return new BookingStatusResponse(bookingOwnership.find(userId, bookingId).getBookingStatus());
    }

    @Override
    @Transactional(readOnly = true)
    public List<BookingResponse> getBookings(Long userId) {
        return bookingRepository.findByUserIdOrderByIdDesc(userId).stream().map(bookingMapper::toResponse).toList();
    }

    private boolean hasSpace(Inventory night, BookingRequest request) {
        int free = night.getTotalCount() - night.getBookedCount() - night.getReservedCount();
        return !night.getClosed() && free >= request.roomsCount();
    }

    private BigDecimal totalPrice(List<Inventory> nights, int roomsCount) {
        return nights.stream().map(Inventory::getPrice).reduce(BigDecimal.ZERO, BigDecimal::add)
                .multiply(BigDecimal.valueOf(roomsCount));
    }

    private void requireOpenReservation(Booking booking) {
        if (booking.getBookingStatus() != BookingStatus.RESERVED) {
            throw new ConflictException("Guests can only be added to a new reservation");
        }
        if (booking.isHoldOver(clock.instant())) {
            throw new ConflictException("The reservation has expired");
        }
    }

    private List<Guest> findOwnGuests(Long userId, Set<Long> guestIds) {
        List<Guest> guests = guestRepository.findAndLockByIds(guestIds);
        if (guests.size() != guestIds.size()) {
            throw new ResourceNotFoundException("Guest not found");
        }
        if (!guests.stream().allMatch(guest -> guest.getUser().getId().equals(userId))) {
            throw new AccessDeniedException("Guest belongs to another user");
        }
        return guests;
    }
}
