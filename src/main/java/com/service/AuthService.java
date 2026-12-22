package com.service;

import com.dto.auth.AuthTokens;
import com.dto.auth.LoginRequest;
import com.dto.auth.SignUpRequest;
import com.dto.user.UserResponse;

public interface AuthService {

    UserResponse signUp(SignUpRequest request);

    AuthTokens logIn(LoginRequest request);

    String refreshAccessToken(String refreshToken);
}
