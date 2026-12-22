package com.dto.hotel;

import com.dto.validation.DateOrder;
import com.dto.validation.StorableDate;

import java.time.LocalDate;

@DateOrder(start = "startDate", end = "endDate")
public record HotelReportRequest(@StorableDate LocalDate startDate, @StorableDate LocalDate endDate) {
}
