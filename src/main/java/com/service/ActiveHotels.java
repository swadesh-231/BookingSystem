package com.service;

import com.repository.HotelRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.function.Consumer;

@Slf4j
@Component
@RequiredArgsConstructor
public class ActiveHotels {

    private final HotelRepository hotelRepository;

    public void forEach(String task, Consumer<Long> action) {
        for (Long hotelId : hotelRepository.findActiveIds()) {
            try {
                action.accept(hotelId);
            } catch (RuntimeException exception) {
                log.error("Could not {} for hotel {}", task, hotelId, exception);
            }
        }
    }
}
