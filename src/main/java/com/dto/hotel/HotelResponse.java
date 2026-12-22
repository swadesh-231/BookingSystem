package com.dto.hotel;

import java.util.List;

public record HotelResponse(Long id, String name, String city, List<String> photos, List<String> amenities,
                            ContactInfoResponse contactInfo, boolean active) {
}
