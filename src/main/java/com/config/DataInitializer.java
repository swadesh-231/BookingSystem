package com.config;

import com.entity.User;
import com.entity.enums.Role;
import com.repository.UserRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.EnumSet;
import java.util.Locale;

@Slf4j
@Configuration
@EnableConfigurationProperties(HotelManagerProperties.class)
public class DataInitializer {

    @Bean
    CommandLineRunner createHotelManager(UserRepository userRepository, PasswordEncoder passwordEncoder,
                                         HotelManagerProperties properties) {
        return arguments -> {
            if (!properties.isConfigured()) {
                return;
            }
            String email = properties.email().strip().toLowerCase(Locale.ROOT);
            if (userRepository.existsByEmail(email)) {
                return;
            }
            userRepository.save(User.builder()
                    .name("Hotel Manager")
                    .email(email)
                    .password(passwordEncoder.encode(properties.password()))
                    .roles(EnumSet.of(Role.GUEST, Role.HOTEL_MANAGER))
                    .build());
            log.info("Created the configured hotel manager account");
        };
    }
}
