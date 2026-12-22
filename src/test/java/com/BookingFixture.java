package com;

import com.entity.enums.Role;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.test.web.servlet.ResultActions;

import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.http.HttpMethod.PATCH;
import static org.springframework.http.HttpMethod.POST;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

public abstract class BookingFixture extends AcceptanceTest {

    protected static final LocalDate TODAY = LocalDate.of(2026, 3, 1);
    protected static final LocalDate CHECK_IN = LocalDate.of(2026, 4, 1);

    protected Long manager;
    protected Long hotel;
    protected Long room;
    protected Long asha;
    protected Long ravi;

    @BeforeEach
    void createBookableHotel() throws Exception {
        clock.setDate(TODAY);
        manager = createUser("Manager", Role.HOTEL_MANAGER);
        asha = createUser("Asha");
        ravi = createUser("Ravi");
        hotel = createHotel(manager, "Mumbai", false);
        room = createRoom(hotel, "1000", 5);
        callAs(manager, PATCH, "/admin/hotels/" + hotel + "/activate").andExpect(status().isNoContent());
    }

    protected ResultActions reserve(Long userId, LocalDate checkIn, LocalDate checkOut, int roomsCount) throws Exception {
        return callAs(userId, POST, "/bookings/init", """
                {"hotelId": %d, "roomId": %d, "checkInDate": "%s", "checkOutDate": "%s", "roomsCount": %d}"""
                .formatted(hotel, room, checkIn, checkOut, roomsCount));
    }

    protected Long reserved(Long userId, int nights, int roomsCount) throws Exception {
        return idOf(reserve(userId, CHECK_IN, CHECK_IN.plusDays(nights), roomsCount).andExpect(status().isOk()));
    }

    protected Long withGuests(Long userId, int nights, int roomsCount) throws Exception {
        Long booking = reserved(userId, nights, roomsCount);
        addGuests(userId, booking, List.of(addGuest(userId, "Meera"))).andExpect(status().isOk());
        return booking;
    }

    protected Long addGuest(Long userId, String name) throws Exception {
        return idOf(callAs(userId, POST, "/users/guests", "{\"name\": \"" + name + "\"}").andExpect(status().isCreated()));
    }

    protected ResultActions addGuests(Long userId, Long bookingId, List<Long> guestIds) throws Exception {
        return callAs(userId, POST, "/bookings/" + bookingId + "/addGuests", guestIds.toString());
    }

    protected Long idOf(ResultActions result) throws Exception {
        return JsonPath.<Number>read(result.andReturn().getResponse().getContentAsString(), "$.data.id").longValue();
    }

    protected String statusOf(Long bookingId) {
        return jdbc.queryForObject("select booking_status from bookings where id = ?", String.class, bookingId);
    }

    protected List<String> counts() {
        return jdbc.queryForList("""
                select date || ' reserved ' || reserved_count || ' booked ' || booked_count from inventory
                where reserved_count > 0 or booked_count > 0 order by room_id, date""", String.class);
    }

    protected void expectCountsToMatchBookings() {
        assertThat(jdbc.queryForList("""
                select i.date from inventory i
                left join bookings b on b.room_id = i.room_id and i.date >= b.check_in_date and i.date < b.check_out_date
                group by i.id
                having i.reserved_count <> coalesce(sum(b.rooms_count) filter (where b.booking_status in
                           ('RESERVED', 'GUESTS_ADDED', 'PAYMENTS_PENDING')), 0)
                    or i.booked_count <> coalesce(sum(b.rooms_count) filter (where b.booking_status = 'CONFIRMED'), 0)""",
                LocalDate.class)).as("dates whose counts do not match the bookings").isEmpty();
    }
}
