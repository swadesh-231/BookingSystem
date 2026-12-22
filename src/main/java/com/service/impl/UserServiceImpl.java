package com.service.impl;

import com.dto.user.ProfileUpdateRequest;
import com.dto.user.UserResponse;
import com.entity.User;
import com.exception.ResourceNotFoundException;
import com.mapper.UserMapper;
import com.repository.UserRepository;
import com.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class UserServiceImpl implements UserService {

    private final UserRepository userRepository;
    private final UserMapper userMapper;

    @Override
    @Transactional(readOnly = true)
    public UserResponse getProfile(Long userId) {
        return userMapper.toResponse(findUser(userId));
    }

    @Override
    @Transactional
    public void updateProfile(Long userId, ProfileUpdateRequest request) {
        userMapper.update(request, findUser(userId));
    }

    @Override
    @Transactional
    public void becomeHotelManager(Long userId) {
        userRepository.grantHotelManager(userId);
    }

    private User findUser(Long userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
    }
}
