package com.controller;

import com.BookingFixture;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.test.web.servlet.ResultActions;

import java.time.Duration;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.http.HttpMethod.GET;
import static org.springframework.http.HttpMethod.PATCH;
import static org.springframework.http.HttpMethod.POST;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class BookingAcceptanceTests extends BookingFixture {

    @Test
    void reservesRoomsForEachNight() throws Exception {
        reserve(asha, CHECK_IN, CHECK_IN.plusDays(3), 2)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.id").isNumber())
                .andExpect(jsonPath("$.data.roomsCount").value(2))
                .andExpect(jsonPath("$.data.checkInDate").value("2026-04-01"))
                .andExpect(jsonPath("$.data.checkOutDate").value("2026-04-04"))
                .andExpect(jsonPath("$.data.bookingStatus").value("RESERVED"))
                .andExpect(jsonPath("$.data.amount").value(6000.0))
                .andExpect(jsonPath("$.data.guests").isEmpty())
                .andExpect(jsonPath("$.data.createdAt").isNotEmpty())
                .andExpect(jsonPath("$.data.updatedAt").isNotEmpty())
                .andExpect(jsonPath("$.data.expiresAt").value(clock.instant().plus(Duration.ofMinutes(10)).toString()))
                .andExpect(jsonPath("$.data.user").doesNotExist());

        assertThat(counts()).containsExactly("2026-04-01 reserved 2 booked 0", "2026-04-02 reserved 2 booked 0",
                "2026-04-03 reserved 2 booked 0");
        expectCountsToMatchBookings();
    }

    @Test
    void chargesTheStoredPriceOfEachNight() throws Exception {
        setNight("2026-04-01", "price = 1000.10");
        setNight("2026-04-02", "price = 2000.05");
        setNight("2026-04-03", "price = 9999");

        reserve(asha, CHECK_IN, CHECK_IN.plusDays(2), 2).andExpect(jsonPath("$.data.amount").value(6000.30));
    }

    @ParameterizedTest
    @ValueSource(strings = {"booked_count = 4", "reserved_count = 4", "closed = true"})
    void changesNothingWhenOneNightIsShort(String change) throws Exception {
        setNight("2026-04-02", change);
        List<String> before = counts();

        reserve(asha, CHECK_IN, CHECK_IN.plusDays(3), 2)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error.message").value("Not enough rooms are available"));

        assertThat(counts()).isEqualTo(before);
        assertThat(bookingCount()).isZero();
    }

    @Test
    void sellsExactlyTheLastRooms() throws Exception {
        reserve(asha, CHECK_IN, CHECK_IN.plusDays(1), 6).andExpect(status().isConflict());
        reserve(asha, CHECK_IN, CHECK_IN.plusDays(1), 5).andExpect(status().isOk());
        reserve(ravi, CHECK_IN, CHECK_IN.plusDays(1), 1).andExpect(status().isConflict());

        reserve(ravi, CHECK_IN.plusDays(1), CHECK_IN.plusDays(2), 5).andExpect(status().isOk());
        expectCountsToMatchBookings();
    }

    @Test
    void acceptsStayStartingToday() throws Exception {
        reserve(asha, TODAY, TODAY.plusDays(1), 1).andExpect(status().isOk());
    }

    @ParameterizedTest
    @CsvSource({
            "2026-02-28, 2026-03-02, 1, checkInDate",
            "2026-04-01, 2026-04-01, 1, checkOutDate",
            "2026-04-02, 2026-04-01, 1, checkOutDate",
            "2026-04-01, 2026-07-01, 1, checkOutDate",
            "2026-04-01, 2026-04-02, 0, roomsCount",
            "2026-04-01, 2026-04-02, -1, roomsCount"
    })
    void rejectsInvalidStay(LocalDate checkIn, LocalDate checkOut, int roomsCount, String field) throws Exception {
        reserve(asha, checkIn, checkOut, roomsCount)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.subErrors").value(hasItem(startsWith(field + ": "))));

        assertThat(bookingCount()).isZero();
    }

    @Test
    void rejectsMissingFields() throws Exception {
        callAs(asha, POST, "/bookings/init", "{}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.subErrors.length()").value(5));
    }

    @Test
    void refusesStayBeyondTheInventoryHorizon() throws Exception {
        reserve(asha, LocalDate.of(2027, 3, 1), LocalDate.of(2027, 3, 3), 1).andExpect(status().isConflict());

        assertThat(counts()).isEmpty();
    }

    @Test
    void refusesUnknownInactiveAndMismatchedHotels() throws Exception {
        Long inactive = createHotel(manager, "Pune", false);
        Long inactiveRoom = createRoom(inactive, "1000", 5);
        createInventory(inactiveRoom, CHECK_IN, 3, "1000");
        Long otherHotel = createHotel(manager, "Delhi", true);

        for (Long[] pair : new Long[][]{{inactive, inactiveRoom}, {otherHotel, room}, {999_999L, room}, {hotel, 999_999L}}) {
            hotelAndRoom(pair[0], pair[1]).andExpect(status().isNotFound());
        }
        assertThat(bookingCount()).isZero();
    }

    @Test
    void addsOwnGuestsOnce() throws Exception {
        Long booking = reserved(asha, 1, 1);
        Long meera = addGuest(asha, "Meera");
        Long arun = addGuest(asha, "Arun");

        addGuests(asha, booking, List.of(arun, meera, arun))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.bookingStatus").value("GUESTS_ADDED"))
                .andExpect(jsonPath("$.data.guests[*].id").value(contains(meera.intValue(), arun.intValue())))
                .andExpect(jsonPath("$.data.guests[*].name").value(contains("Meera", "Arun")));

        addGuests(asha, booking, List.of(meera)).andExpect(status().isConflict());
        assertThat(guestLinks()).isEqualTo(2);
    }

    @Test
    void refusesGuestsOfOtherUsers() throws Exception {
        Long booking = reserved(asha, 1, 1);

        addGuests(asha, booking, List.of(addGuest(asha, "Meera"), addGuest(ravi, "Hidden")))
                .andExpect(status().isForbidden());

        assertThat(guestLinks()).isZero();
        assertThat(statusOf(booking)).isEqualTo("RESERVED");
    }

    @Test
    void refusesUnknownGuests() throws Exception {
        addGuests(asha, reserved(asha, 1, 1), List.of(addGuest(asha, "Meera"), 999_999L))
                .andExpect(status().isNotFound());

        assertThat(guestLinks()).isZero();
    }

    @ParameterizedTest
    @ValueSource(strings = {"[]", "[null]", "[0]", "[-1]", "[\"x\"]", "{}", "null"})
    void rejectsInvalidGuestLists(String body) throws Exception {
        callAs(asha, POST, "/bookings/" + reserved(asha, 1, 1) + "/addGuests", body).andExpect(status().isBadRequest());
    }

    @Test
    void limitsGuestsToTheCapacityOfTheRooms() throws Exception {
        List<Long> guests = List.of(addGuest(asha, "A"), addGuest(asha, "B"), addGuest(asha, "C"));

        addGuests(asha, reserved(asha, 1, 1), guests)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error.message").value("The booked rooms hold at most 2 guests"));
        addGuests(asha, reserved(asha, 1, 2), guests).andExpect(status().isOk());
    }

    @Test
    void refusesGuestsAfterTheHoldEnded() throws Exception {
        Long booking = reserved(asha, 1, 1);
        Long meera = addGuest(asha, "Meera");
        clock.advance(Duration.ofMinutes(10));

        addGuests(asha, booking, List.of(meera)).andExpect(status().isConflict());

        assertThat(statusOf(booking)).isEqualTo("RESERVED");
    }

    @Test
    void acceptsGuestsUntilTheHoldEnds() throws Exception {
        Long booking = reserved(asha, 1, 1);
        Long meera = addGuest(asha, "Meera");
        clock.advance(Duration.ofMinutes(10).minusSeconds(1));

        addGuests(asha, booking, List.of(meera)).andExpect(status().isOk());
    }

    @Test
    void protectsBookingsOfOtherUsers() throws Exception {
        Long booking = reserved(asha, 1, 1);

        callAs(ravi, GET, "/bookings/" + booking + "/status").andExpect(status().isForbidden());
        addGuests(ravi, booking, List.of(addGuest(ravi, "Mine"))).andExpect(status().isForbidden());
        callAs(asha, GET, "/bookings/999999/status").andExpect(status().isNotFound());
        addGuests(asha, 999_999L, List.of(1L)).andExpect(status().isNotFound());
        mockMvc.perform(post("/bookings/init")).andExpect(status().isUnauthorized());
    }

    @Test
    void tellsTheStatus() throws Exception {
        callAs(asha, GET, "/bookings/" + reserved(asha, 1, 1) + "/status")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.bookingStatus").value("RESERVED"));
    }

    @Test
    void listsOwnBookingsNewestFirst() throws Exception {
        Long first = withGuests(asha, 1, 1);
        reserved(ravi, 1, 1);
        Long second = reserved(asha, 2, 1);

        callAs(asha, GET, "/users/myBookings")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[*].id").value(contains(second.intValue(), first.intValue())))
                .andExpect(jsonPath("$.data[1].guests[0].name").value("Meera"))
                .andExpect(jsonPath("$.data[0].guests").isEmpty());
        callAs(manager, GET, "/users/myBookings").andExpect(jsonPath("$.data").isEmpty());
    }

    @Test
    void keepsTheAmountWhenPricesChange() throws Exception {
        Long booking = reserved(asha, 1, 1);

        callAs(manager, PATCH, "/admin/inventory/rooms/" + room, """
                {"startDate": "2026-04-01", "endDate": "2026-04-01", "surgeFactor": 3}""")
                .andExpect(status().isNoContent());

        assertThat(jdbc.queryForObject("select amount::text from bookings where id = ?", String.class, booking))
                .isEqualTo("1000.00");
    }

    private ResultActions hotelAndRoom(Long hotelId, Long roomId) throws Exception {
        return callAs(asha, POST, "/bookings/init", """
                {"hotelId": %d, "roomId": %d, "checkInDate": "2026-04-01", "checkOutDate": "2026-04-02", "roomsCount": 1}"""
                .formatted(hotelId, roomId));
    }

    private void setNight(String date, String change) {
        jdbc.update("update inventory set " + change + " where room_id = ? and date = ?::date", room, date);
    }

    private Integer bookingCount() {
        return jdbc.queryForObject("select count(*) from bookings", Integer.class);
    }

    private Integer guestLinks() {
        return jdbc.queryForObject("select count(*) from booking_guests", Integer.class);
    }
}
