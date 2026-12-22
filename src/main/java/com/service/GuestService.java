package com.service;

import com.dto.guest.GuestRequest;
import com.dto.guest.GuestResponse;

import java.util.List;

public interface GuestService {

    List<GuestResponse> getGuests(Long userId);

    GuestResponse addGuest(Long userId, GuestRequest request);

    void updateGuest(Long userId, Long guestId, GuestRequest request);

    void deleteGuest(Long userId, Long guestId);
}
