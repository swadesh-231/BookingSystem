package com.security.service;

import com.dto.auth.LoginRequest;
import com.dto.auth.SignUpRequest;
import com.dto.user.UserResponse;
import com.entity.User;
import com.entity.enums.Role;
import com.exception.ConflictException;
import com.mapper.UserMapper;
import com.repository.UserRepository;
import com.security.dto.AuthTokens;
import com.security.jwt.JwtService;
import org.hibernate.exception.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.EnumSet;
import java.util.Locale;
import java.util.Optional;

@Service
public class AuthServiceImpl implements AuthService {

    private static final String EMAIL_CONSTRAINT_PREFIX = "users_email";

    private final UserRepository userRepository;
    private final UserMapper userMapper;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final String unknownUserHash;

    public AuthServiceImpl(UserRepository userRepository, UserMapper userMapper,
                           PasswordEncoder passwordEncoder, JwtService jwtService) {
        this.userRepository = userRepository;
        this.userMapper = userMapper;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.unknownUserHash = passwordEncoder.encode("unknown-user");
    }

    @Override
    public UserResponse signUp(SignUpRequest request) {
        String email = normalize(request.email());
        if (userRepository.existsByEmail(email)) {
            throw emailTaken();
        }
        User user = User.builder()
                .name(request.name())
                .email(email)
                .password(passwordEncoder.encode(request.password()))
                .roles(EnumSet.of(Role.GUEST))
                .build();
        try {
            return userMapper.toResponse(userRepository.saveAndFlush(user));
        } catch (DataIntegrityViolationException exception) {
            throw isEmailTaken(exception) ? emailTaken() : exception;
        }
    }

    @Override
    public AuthTokens logIn(LoginRequest request) {
        Optional<User> user = userRepository.findByEmail(normalize(request.email()));
        String hash = user.map(User::getPassword).orElse(unknownUserHash);
        boolean passwordMatches = passwordEncoder.matches(request.password(), hash);
        return user.filter(found -> passwordMatches)
                .map(found -> new AuthTokens(
                        jwtService.createAccessToken(found.getId()), jwtService.createRefreshToken(found.getId())))
                .orElseThrow(() -> new BadCredentialsException("Invalid email or password"));
    }

    @Override
    public String refreshAccessToken(String refreshToken) {
        Long userId = jwtService.readRefreshToken(refreshToken);
        if (!userRepository.existsById(userId)) {
            throw new BadCredentialsException("Invalid or expired token");
        }
        return jwtService.createAccessToken(userId);
    }

    private boolean isEmailTaken(DataIntegrityViolationException exception) {
        return exception.getCause() instanceof ConstraintViolationException violation
                && violation.getConstraintName() != null
                && violation.getConstraintName().startsWith(EMAIL_CONSTRAINT_PREFIX);
    }

    private String normalize(String email) {
        return email.toLowerCase(Locale.ROOT);
    }

    private ConflictException emailTaken() {
        return new ConflictException("Email is already registered");
    }
}
