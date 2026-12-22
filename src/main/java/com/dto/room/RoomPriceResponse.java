package com.dto.room;

import java.math.BigDecimal;
import java.util.List;

public record RoomPriceResponse(Long id, String type, List<String> photos, List<String> amenities, BigDecimal price) {
}
