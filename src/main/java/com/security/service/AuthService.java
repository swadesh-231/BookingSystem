package com.security.service;

import com.dto.auth.LoginRequest;
import com.dto.auth.SignUpRequest;
import com.dto.user.UserResponse;
import com.security.dto.AuthTokens;

public interface AuthService {

    UserResponse signUp(SignUpRequest request);

    AuthTokens logIn(LoginRequest request);

    String refreshAccessToken(String refreshToken);
}
