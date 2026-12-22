package com.service.impl;

import com.dto.booking.BookingResponse;
import com.dto.hotel.HotelReportRequest;
import com.dto.hotel.HotelReportResponse;
import com.entity.enums.BookingStatus;
import com.mapper.BookingMapper;
import com.repository.BookingRepository;
import com.repository.projection.Revenue;
import com.service.ReportService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ReportServiceImpl implements ReportService {

    private final BookingRepository bookingRepository;
    private final HotelOwnership hotelOwnership;
    private final BookingMapper bookingMapper;
    private final Clock clock;

    @Override
    public List<BookingResponse> getBookings(Long userId, Long hotelId) {
        hotelOwnership.find(userId, hotelId);
        return bookingRepository.findByHotelIdOrderByIdDesc(hotelId).stream().map(bookingMapper::toResponse).toList();
    }

    @Override
    public HotelReportResponse getReport(Long userId, Long hotelId, HotelReportRequest request) {
        hotelOwnership.find(userId, hotelId);
        LocalDate endDate = request.endDate() == null ? LocalDate.now(clock) : request.endDate();
        LocalDate startDate = request.startDate() == null ? endDate.minusMonths(1) : request.startDate();
        Revenue revenue = bookingRepository.sumRevenue(hotelId, BookingStatus.CONFIRMED,
                startOf(startDate), startOf(endDate.plusDays(1)));
        return new HotelReportResponse(revenue.getBookingCount(), revenue.getTotal(), average(revenue));
    }

    private Instant startOf(LocalDate date) {
        return date.atStartOfDay(clock.getZone()).toInstant();
    }

    private BigDecimal average(Revenue revenue) {
        return revenue.getBookingCount() == 0
                ? BigDecimal.ZERO
                : revenue.getTotal().divide(BigDecimal.valueOf(revenue.getBookingCount()), 2, RoundingMode.HALF_UP);
    }
}
