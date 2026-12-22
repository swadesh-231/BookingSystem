package com.service.impl;

import com.dto.guest.GuestRequest;
import com.dto.guest.GuestResponse;
import com.entity.Guest;
import com.exception.ConflictException;
import com.exception.ResourceNotFoundException;
import com.mapper.GuestMapper;
import com.repository.GuestRepository;
import com.repository.UserRepository;
import com.service.GuestService;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class GuestServiceImpl implements GuestService {

    private final GuestRepository guestRepository;
    private final UserRepository userRepository;
    private final GuestMapper guestMapper;

    @Override
    @Transactional(readOnly = true)
    public List<GuestResponse> getGuests(Long userId) {
        return guestRepository.findByUserIdOrderById(userId).stream().map(guestMapper::toResponse).toList();
    }

    @Override
    @Transactional
    public GuestResponse addGuest(Long userId, GuestRequest request) {
        Guest guest = guestMapper.toEntity(request, userRepository.getReferenceById(userId));
        return guestMapper.toResponse(guestRepository.save(guest));
    }

    @Override
    @Transactional
    public void updateGuest(Long userId, Long guestId, GuestRequest request) {
        guestMapper.update(request, findOwnGuest(userId, guestId));
    }

    @Override
    @Transactional
    public void deleteGuest(Long userId, Long guestId) {
        guestRepository.delete(findOwnGuest(userId, guestId));
        try {
            guestRepository.flush();
        } catch (DataIntegrityViolationException exception) {
            throw new ConflictException("Guest is on a booking");
        }
    }

    private Guest findOwnGuest(Long userId, Long guestId) {
        Guest guest = guestRepository.findById(guestId)
                .orElseThrow(() -> new ResourceNotFoundException("Guest not found"));
        if (!guest.getUser().getId().equals(userId)) {
            throw new AccessDeniedException("Guest belongs to another user");
        }
        return guest;
    }
}
