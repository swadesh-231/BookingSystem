package com.dto.hotel;

import java.math.BigDecimal;

public record HotelReportResponse(long bookingCount, BigDecimal totalRevenue, BigDecimal avgRevenue) {
}
