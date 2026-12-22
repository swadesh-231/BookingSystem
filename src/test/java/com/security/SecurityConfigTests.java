package com.security;

import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class SecurityConfigTests {

    @Test
    void spendsTheSameHashingWorkOnUnknownEmails() {
        PasswordEncoder passwordEncoder = mock(PasswordEncoder.class);
        when(passwordEncoder.encode(any())).thenReturn("placeholder-hash");
        AuthenticationManager manager = new SecurityConfig().authenticationManager(email -> {
            throw new UsernameNotFoundException(email);
        }, passwordEncoder);

        assertThatExceptionOfType(BadCredentialsException.class).isThrownBy(() -> manager.authenticate(
                UsernamePasswordAuthenticationToken.unauthenticated("nobody@example.com", "correct-horse")));

        verify(passwordEncoder).matches("correct-horse", "placeholder-hash");
    }
}
