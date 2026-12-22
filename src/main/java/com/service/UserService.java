package com.service;

import com.dto.user.ProfileUpdateRequest;
import com.dto.user.UserResponse;

public interface UserService {

    UserResponse getProfile(Long userId);

    void updateProfile(Long userId, ProfileUpdateRequest request);

    void becomeHotelManager(Long userId);
}
