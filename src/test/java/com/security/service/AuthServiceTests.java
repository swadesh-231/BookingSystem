package com.security.service;

import com.dto.auth.LoginRequest;
import com.dto.auth.SignUpRequest;
import com.mapper.UserMapper;
import com.repository.UserRepository;
import com.security.jwt.JwtService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthServiceTests {

    @Mock
    private UserRepository userRepository;

    @Mock
    private UserMapper userMapper;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private JwtService jwtService;

    @Mock
    private AuthenticationManager authenticationManager;

    @Test
    void hidesWhyTheLoginFailed() {
        when(authenticationManager.authenticate(any())).thenThrow(new BadCredentialsException("internal reason"));

        assertThatExceptionOfType(BadCredentialsException.class)
                .isThrownBy(() -> authService().logIn(new LoginRequest("nobody@example.com", "correct-horse")))
                .withMessage("Invalid email or password");
    }

    @Test
    void doesNotReportOtherDatabaseErrorsAsTakenEmail() {
        DataIntegrityViolationException unrelated = new DataIntegrityViolationException("value too long");
        when(userRepository.saveAndFlush(any())).thenThrow(unrelated);

        assertThatThrownBy(() -> authService().signUp(new SignUpRequest("Asha", "asha@example.com", "correct-horse")))
                .isSameAs(unrelated);
    }

    private AuthService authService() {
        return new AuthServiceImpl(userRepository, userMapper, passwordEncoder, jwtService, authenticationManager);
    }
}
