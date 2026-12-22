package com.controller;

import com.PaymentFixture;
import com.entity.enums.BookingStatus;
import com.entity.enums.Role;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.test.web.servlet.ResultActions;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.http.HttpMethod.GET;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class HotelReportAcceptanceTests extends PaymentFixture {

    @Test
    void listsAllBookingsOfTheHotelNewestFirst() throws Exception {
        acceptSessions();
        Long first = confirmed(asha, 1, 1);
        Long second = reserved(ravi, 1, 1);
        Long otherHotel = createHotel(manager, "Pune", true);
        createBooking(asha, createRoom(otherHotel, "1", 1), BookingStatus.CONFIRMED, CHECK_IN, CHECK_IN.plusDays(1), 1);

        callAs(manager, GET, "/admin/hotels/" + hotel + "/bookings")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[*].id").value(contains(second.intValue(), first.intValue())))
                .andExpect(jsonPath("$.data[1].bookingStatus").value("CONFIRMED"))
                .andExpect(jsonPath("$.data[1].guests[0].name").value("Meera"));
    }

    @Test
    void countsOnlyConfirmedBookingsIncludingBothBoundaryDays() throws Exception {
        booking(BookingStatus.CONFIRMED, "100.00", "2026-02-01T00:00:00+05:30");
        booking(BookingStatus.CONFIRMED, "200.01", "2026-02-10T23:59:59.999+05:30");
        booking(BookingStatus.CONFIRMED, "4000", "2026-01-31T23:59:59.999+05:30");
        booking(BookingStatus.CONFIRMED, "4000", "2026-02-11T00:00:00+05:30");
        booking(BookingStatus.CANCELLED, "4000", "2026-02-05T00:00:00+05:30");
        booking(BookingStatus.PAYMENTS_PENDING, "4000", "2026-02-05T00:00:00+05:30");

        expectReport(report("?startDate=2026-02-01&endDate=2026-02-10"), 2, 300.01, 150.01);
        expectReport(report("?startDate=2026-02-10&endDate=2026-02-10"), 1, 200.01, 200.01);
    }

    @Test
    void coversTheLastMonthByDefault() throws Exception {
        booking(BookingStatus.CONFIRMED, "100", "2026-02-01T00:00:00+05:30");
        booking(BookingStatus.CONFIRMED, "300", "2026-03-01T12:00:00+05:30");
        booking(BookingStatus.CONFIRMED, "4000", "2026-01-31T23:59:59+05:30");
        booking(BookingStatus.CONFIRMED, "50", "2025-12-20T00:00:00+05:30");

        expectReport(report(""), 2, 400.0, 200.0);
        expectReport(report("?startDate=2026-02-02"), 1, 300.0, 300.0);
        expectReport(report("?endDate=2026-01-01"), 1, 50.0, 50.0);
    }

    @Test
    void reportsZeroWithoutBookings() throws Exception {
        expectReport(report(""), 0, 0, 0);
        expectReport(report("?startDate=2030-01-01"), 0, 0, 0);
    }

    @ParameterizedTest
    @CsvSource({
            "?startDate=2026-02-02&endDate=2026-02-01, endDate",
            "?startDate=yesterday, startDate",
            "?endDate=%2B999999999-12-31, endDate",
            "?startDate=-999999999-01-01, startDate"
    })
    void rejectsInvalidRange(String query, String field) throws Exception {
        report(query)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.subErrors").value(hasItem(startsWith(field + ": "))));
    }

    @Test
    void protectsHotelsOfOtherManagers() throws Exception {
        Long otherManager = createUser("Other", Role.HOTEL_MANAGER);

        for (String path : new String[]{"/bookings", "/reports"}) {
            callAs(otherManager, GET, "/admin/hotels/" + hotel + path).andExpect(status().isForbidden());
            callAs(asha, GET, "/admin/hotels/" + hotel + path).andExpect(status().isForbidden());
            callAs(manager, GET, "/admin/hotels/999999" + path).andExpect(status().isNotFound());
        }
    }

    private void booking(BookingStatus state, String amount, String createdAt) {
        Long id = createBooking(asha, room, state, CHECK_IN, CHECK_IN.plusDays(1), 1);
        jdbc.update("update bookings set amount = ?::numeric, created_at = ?::timestamptz where id = ?", amount, createdAt, id);
    }

    private ResultActions report(String query) throws Exception {
        return callAs(manager, GET, "/admin/hotels/" + hotel + "/reports" + query);
    }

    private void expectReport(ResultActions result, int count, double total, double average) throws Exception {
        result.andExpect(status().isOk())
                .andExpect(jsonPath("$.data.bookingCount").value(count))
                .andExpect(jsonPath("$.data.totalRevenue").value(total))
                .andExpect(jsonPath("$.data.avgRevenue").value(average));
    }
}
