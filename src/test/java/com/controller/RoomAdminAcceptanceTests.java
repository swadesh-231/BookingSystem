package com.controller;

import com.AcceptanceTest;
import com.entity.enums.BookingStatus;
import com.entity.enums.Role;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.http.HttpMethod.DELETE;
import static org.springframework.http.HttpMethod.GET;
import static org.springframework.http.HttpMethod.POST;
import static org.springframework.http.HttpMethod.PUT;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class RoomAdminAcceptanceTests extends AcceptanceTest {

    private static final String DELUXE = """
            {"type": "Deluxe", "basePrice": 2500.50, "photos": ["bed.jpg"], "amenities": ["tv"],
             "totalCount": 4, "capacity": 2}""";

    private Long manager;
    private Long otherManager;
    private Long hotel;

    @BeforeEach
    void createHotels() {
        manager = createUser("Asha", Role.HOTEL_MANAGER);
        otherManager = createUser("Ravi", Role.HOTEL_MANAGER);
        hotel = createHotel(manager, "Mumbai", false);
    }

    @Test
    void createsRoomInHotel() throws Exception {
        callAs(manager, POST, rooms(hotel), DELUXE)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.id").isNumber())
                .andExpect(jsonPath("$.data.type").value("Deluxe"))
                .andExpect(jsonPath("$.data.basePrice").value(2500.50))
                .andExpect(jsonPath("$.data.photos").value(contains("bed.jpg")))
                .andExpect(jsonPath("$.data.amenities").value(contains("tv")))
                .andExpect(jsonPath("$.data.totalCount").value(4))
                .andExpect(jsonPath("$.data.capacity").value(2))
                .andExpect(jsonPath("$.data.hotel").doesNotExist());

        assertThat(jdbc.queryForObject("select hotel_id from rooms", Long.class)).isEqualTo(hotel);
    }

    @Test
    void ignoresIdSentWhenCreating() throws Exception {
        Long existing = createRoom(createHotel(otherManager, "Pune", false), "900", 1);

        callAs(manager, POST, rooms(hotel), """
                {"id": %d, "type": "Suite", "basePrice": 1, "totalCount": 1, "capacity": 1}""".formatted(existing))
                .andExpect(status().isCreated());

        assertThat(jdbc.queryForObject("select type from rooms where id = ?", String.class, existing)).isEqualTo("Deluxe");
    }

    @Test
    void listsRoomsOfOneHotel() throws Exception {
        Long first = createRoom(hotel, "1000", 1);
        createRoom(createHotel(manager, "Pune", false), "1000", 1);
        Long second = createRoom(hotel, "500", 1);

        callAs(manager, GET, rooms(hotel))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[*].id").value(contains(first.intValue(), second.intValue())));
    }

    @Test
    void readsAndReplacesRoom() throws Exception {
        Long room = createRoom(hotel, "1000", 1);

        callAs(manager, PUT, rooms(hotel) + "/" + room, DELUXE)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.basePrice").value(2500.50));

        callAs(manager, GET, rooms(hotel) + "/" + room)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.id").value(room))
                .andExpect(jsonPath("$.data.basePrice").value(2500.50))
                .andExpect(jsonPath("$.data.totalCount").value(4))
                .andExpect(jsonPath("$.data.amenities").value(contains("tv")));
    }

    @Test
    void deletesRoomWithItsInventoryOnly() throws Exception {
        Long room = createRoom(hotel, "1000", 1);
        Long keptRoom = createRoom(hotel, "1000", 1);
        createInventory(room, LocalDate.now(clock), 3, "1000");
        createInventory(keptRoom, LocalDate.now(clock), 2, "1000");

        callAs(manager, DELETE, rooms(hotel) + "/" + room).andExpect(status().isNoContent());

        assertThat(jdbc.queryForList("select id from rooms", Long.class)).containsExactly(keptRoom);
        assertThat(jdbc.queryForList("select room_id from inventory", Long.class)).containsExactly(keptRoom, keptRoom);
    }

    @Test
    void keepsRoomThatHasBooking() throws Exception {
        Long room = createRoom(hotel, "1000", 1);
        LocalDate today = LocalDate.now(clock);
        createInventory(room, today, 3, "1000");
        createBooking(otherManager, room, BookingStatus.CANCELLED, today, today.plusDays(1), 1);

        callAs(manager, DELETE, rooms(hotel) + "/" + room)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error.message").value("Room has bookings"));

        assertThat(jdbc.queryForObject("select count(*) from inventory", Integer.class)).isEqualTo(3);
    }

    @Test
    void hidesRoomBehindOtherHotels() throws Exception {
        Long room = createRoom(createHotel(otherManager, "Pune", false), "1000", 1);
        String wrongPath = rooms(hotel) + "/" + room;

        callAs(manager, GET, wrongPath).andExpect(status().isNotFound());
        callAs(manager, PUT, wrongPath, DELUXE).andExpect(status().isNotFound());
        callAs(manager, DELETE, wrongPath).andExpect(status().isNotFound());

        assertThat(jdbc.queryForObject("select base_price from rooms where id = ?", String.class, room)).isEqualTo("1000.00");
    }

    @Test
    void refusesOtherManagersAndGuests() throws Exception {
        String path = rooms(hotel) + "/" + createRoom(hotel, "1000", 1);

        for (Long caller : new Long[]{otherManager, createUser("Guest")}) {
            callAs(caller, POST, rooms(hotel), DELUXE).andExpect(status().isForbidden());
            callAs(caller, GET, rooms(hotel)).andExpect(status().isForbidden());
            callAs(caller, GET, path).andExpect(status().isForbidden());
            callAs(caller, PUT, path, DELUXE).andExpect(status().isForbidden());
            callAs(caller, DELETE, path).andExpect(status().isForbidden());
        }

        assertThat(jdbc.queryForList("select base_price from rooms", String.class)).containsExactly("1000.00");
    }

    @Test
    void answersNotFoundForUnknownHotelOrRoom() throws Exception {
        callAs(manager, POST, rooms(999_999L), DELUXE).andExpect(status().isNotFound());
        callAs(manager, GET, rooms(999_999L)).andExpect(status().isNotFound());
        callAs(manager, GET, rooms(hotel) + "/999999").andExpect(status().isNotFound());
        callAs(manager, DELETE, rooms(hotel) + "/999999").andExpect(status().isNotFound());
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
            "\"type\": \" \" | type",
            "\"type\": \"a\\u0000\" | type",
            "\"basePrice\": null | basePrice",
            "\"basePrice\": 0 | basePrice",
            "\"basePrice\": -1 | basePrice",
            "\"basePrice\": 10.001 | basePrice",
            "\"basePrice\": 100000000 | basePrice",
            "\"totalCount\": 0 | totalCount",
            "\"totalCount\": 1001 | totalCount",
            "\"capacity\": 101 | capacity",
            "\"totalCount\": null | totalCount",
            "\"capacity\": 0 | capacity",
            "\"capacity\": null | capacity",
            "\"photos\": [\"\"] | photos[0]",
            "\"amenities\": [\"a\\u0000\"] | amenities[0]"
    })
    void rejectsInvalidRoom(String override, String field) throws Exception {
        String body = """
                {"type": "Deluxe", "basePrice": 1000, "totalCount": 1, "capacity": 1, %s}""".formatted(override);

        callAs(manager, POST, rooms(hotel), body)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.subErrors").value(hasItem(startsWith(field + ": "))));

        assertThat(jdbc.queryForObject("select count(*) from rooms", Integer.class)).isZero();
    }

    private String rooms(Long hotelId) {
        return "/admin/hotels/" + hotelId + "/rooms";
    }
}
