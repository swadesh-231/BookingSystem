package com.dto.room;

import java.math.BigDecimal;
import java.util.List;

public record RoomResponse(Long id, String type, BigDecimal basePrice, List<String> photos, List<String> amenities,
                           int totalCount, int capacity) {
}
