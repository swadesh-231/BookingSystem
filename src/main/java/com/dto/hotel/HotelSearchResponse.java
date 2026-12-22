package com.dto.hotel;

import java.math.BigDecimal;
import java.util.List;

public record HotelSearchResponse(Long id, String name, String city, List<String> photos, List<String> amenities,
                                  ContactInfoResponse contactInfo, BigDecimal price) {
}
