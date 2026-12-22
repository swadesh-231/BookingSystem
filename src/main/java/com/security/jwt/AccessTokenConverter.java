package com.security.jwt;

import com.repository.UserRepository;
import com.security.user.CustomUserDetails;
import lombok.RequiredArgsConstructor;
import org.springframework.core.convert.converter.Converter;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.oauth2.jwt.Jwt;

@RequiredArgsConstructor
public class AccessTokenConverter implements Converter<Jwt, AbstractAuthenticationToken> {

    private final UserRepository userRepository;

    @Override
    public AbstractAuthenticationToken convert(Jwt token) {
        CustomUserDetails details = userRepository.findById(JwtService.userIdOf(token))
                .map(CustomUserDetails::new)
                .orElseThrow(() -> new BadCredentialsException("Invalid or expired token"));
        return UsernamePasswordAuthenticationToken.authenticated(details, null, details.getAuthorities());
    }
}
