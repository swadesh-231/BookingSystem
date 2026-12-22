package com.service;

import com.dto.booking.BookingResponse;
import com.dto.hotel.HotelReportRequest;
import com.dto.hotel.HotelReportResponse;

import java.util.List;

public interface ReportService {

    List<BookingResponse> getBookings(Long userId, Long hotelId);

    HotelReportResponse getReport(Long userId, Long hotelId, HotelReportRequest request);
}
