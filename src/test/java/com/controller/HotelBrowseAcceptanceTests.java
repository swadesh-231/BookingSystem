package com.controller;

import com.AcceptanceTest;
import com.entity.enums.Role;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.test.web.servlet.ResultActions;

import java.time.LocalDate;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.nullValue;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.http.HttpMethod.PATCH;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class HotelBrowseAcceptanceTests extends AcceptanceTest {

    private static final String STAY = "checkInDate=2026-04-01&checkOutDate=2026-04-03";

    private Long manager;
    private Long hotel;
    private Long deluxe;

    @BeforeEach
    void createActiveHotel() throws Exception {
        clock.setDate(LocalDate.of(2026, 3, 1));
        manager = createUser("Asha", Role.HOTEL_MANAGER);
        hotel = createHotel(manager, "Mumbai", false);
        deluxe = createRoom(hotel, "1000", 2);
        activate(hotel);
    }

    @Test
    void findsActiveHotelsOfCityIgnoringCase() throws Exception {
        activate(hotelWithRoom("Pune", "500"));
        hotelWithRoom("Mumbai", "500");

        search("mumBAI", STAY + "&roomsCount=1")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content.length()").value(1))
                .andExpect(jsonPath("$.data.content[0].id").value(hotel))
                .andExpect(jsonPath("$.data.content[0].name").value("Sea View"))
                .andExpect(jsonPath("$.data.content[0].city").value("Mumbai"))
                .andExpect(jsonPath("$.data.content[0].photos").isArray())
                .andExpect(jsonPath("$.data.content[0].amenities").isArray())
                .andExpect(jsonPath("$.data.content[0].contactInfo").isMap())
                .andExpect(jsonPath("$.data.content[0].price").value(1000.0))
                .andExpect(jsonPath("$.data.content[0].active").doesNotExist())
                .andExpect(jsonPath("$.data.page").value(0))
                .andExpect(jsonPath("$.data.size").value(10))
                .andExpect(jsonPath("$.data.totalElements").value(1))
                .andExpect(jsonPath("$.data.totalPages").value(1));
    }

    @Test
    void averagesTheNightlyPricesOfTheStay() throws Exception {
        setNight(deluxe, "2026-04-02", "price = 1000.01");
        jdbc.update("update hotel_min_prices set price = 1000.01 where date = '2026-04-02'");
        jdbc.update("update hotel_min_prices set price = 9999 where date = '2026-04-03'");
        setNight(deluxe, "2026-04-03", "price = 9999");

        search("Mumbai", STAY + "&roomsCount=1").andExpect(jsonPath("$.data.content[0].price").value(1000.01));
        info(hotel, STAY + "&roomsCount=1").andExpect(jsonPath("$.data.rooms[0].price").value(1000.01));
    }

    @ParameterizedTest
    @ValueSource(strings = {"booked_count = 2", "reserved_count = 2", "booked_count = 1, reserved_count = 1", "closed = true"})
    void hidesHotelWhenOneNightIsBlocked(String change) throws Exception {
        setNight(deluxe, "2026-04-02", change);

        expectUnavailable(STAY + "&roomsCount=1");
    }

    @Test
    void needsLastNightButNotCheckOutDate() throws Exception {
        setNight(deluxe, "2026-04-03", "closed = true");

        expectAvailable(STAY + "&roomsCount=1");
        expectUnavailable("checkInDate=2026-04-01&checkOutDate=2026-04-04&roomsCount=1");
    }

    @Test
    void doesNotCombineRoomTypesAcrossNights() throws Exception {
        Long suite = createRoom(hotel, "3000", 2);
        createInventory(suite, LocalDate.of(2026, 4, 1), 5, "3000");
        setNight(deluxe, "2026-04-02", "closed = true");
        setNight(suite, "2026-04-01", "closed = true");

        search("Mumbai", STAY + "&roomsCount=1").andExpect(jsonPath("$.data.totalElements").value(0));
    }

    @Test
    void comparesFreeUnitsWithRequestedRooms() throws Exception {
        setNight(deluxe, "2026-04-02", "reserved_count = 1");

        expectAvailable(STAY + "&roomsCount=1");
        expectUnavailable(STAY + "&roomsCount=2");
        expectUnavailable(STAY + "&roomsCount=2147483647");
    }

    @Test
    void findsNothingBeyondTheInventoryHorizon() throws Exception {
        expectAvailable("checkInDate=2027-03-01&checkOutDate=2027-03-02&roomsCount=1");
        expectUnavailable("checkInDate=2027-03-01&checkOutDate=2027-03-03&roomsCount=1");
    }

    @Test
    void sortsByPriceAndPagesWithTotals() throws Exception {
        Long cheap = hotelWithRoom("Mumbai", "400");
        Long sameAsFirst = hotelWithRoom("Mumbai", "1000");
        activate(cheap);
        activate(sameAsFirst);

        search("Mumbai", STAY + "&roomsCount=1&size=2")
                .andExpect(jsonPath("$.data.content[*].id").value(contains(cheap.intValue(), hotel.intValue())))
                .andExpect(jsonPath("$.data.totalElements").value(3))
                .andExpect(jsonPath("$.data.totalPages").value(2));
        search("Mumbai", STAY + "&roomsCount=1&size=2&page=1")
                .andExpect(jsonPath("$.data.content[*].id").value(contains(sameAsFirst.intValue())))
                .andExpect(jsonPath("$.data.page").value(1));
        search("Mumbai", STAY + "&roomsCount=1&size=50&page=1000000")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content").isEmpty())
                .andExpect(jsonPath("$.data.totalElements").value(3));
    }

    @Test
    void showsHotelWithPricePerRoomType() throws Exception {
        Long suite = createRoom(hotel, "3000", 1);
        createInventory(suite, LocalDate.of(2026, 4, 1), 5, "3000");
        setNight(suite, "2026-04-02", "reserved_count = 1");

        info(hotel, STAY + "&roomsCount=1")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.hotel.id").value(hotel))
                .andExpect(jsonPath("$.data.hotel.name").value("Sea View"))
                .andExpect(jsonPath("$.data.rooms[*].id").value(contains(deluxe.intValue(), suite.intValue())))
                .andExpect(jsonPath("$.data.rooms[0].type").value("Deluxe"))
                .andExpect(jsonPath("$.data.rooms[0].photos").isArray())
                .andExpect(jsonPath("$.data.rooms[0].amenities").isArray())
                .andExpect(jsonPath("$.data.rooms[0].price").value(1000.0))
                .andExpect(jsonPath("$.data.rooms[1].price").value(nullValue()));
    }

    @Test
    void hidesInactiveAndUnknownHotels() throws Exception {
        info(hotelWithRoom("Mumbai", "1"), STAY + "&roomsCount=1").andExpect(status().isNotFound());
        info(999_999L, STAY + "&roomsCount=1").andExpect(status().isNotFound());
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
            "checkOutDate=2026-04-03&roomsCount=1 | checkInDate",
            "checkInDate=2026-04-01&roomsCount=1 | checkOutDate",
            "checkInDate=2026-02-28&checkOutDate=2026-04-03&roomsCount=1 | checkInDate",
            "checkInDate=2026-04-01&checkOutDate=2026-04-01&roomsCount=1 | checkOutDate",
            "checkInDate=2026-04-02&checkOutDate=2026-04-01&roomsCount=1 | checkOutDate",
            "checkInDate=2026-04-01&checkOutDate=2026-07-01&roomsCount=1 | checkOutDate",
            "checkInDate=2026-04-01&checkOutDate=2026-04-03 | roomsCount",
            "checkInDate=2026-04-01&checkOutDate=2026-04-03&roomsCount=0 | roomsCount",
            "checkInDate=2026-04-01&checkOutDate=2026-04-03&roomsCount=many | roomsCount",
            "checkInDate=01/04/2026&checkOutDate=2026-04-03&roomsCount=1 | checkInDate"
    })
    void rejectsInvalidStay(String query, String field) throws Exception {
        for (ResultActions result : new ResultActions[]{search("Mumbai", query), info(hotel, query)}) {
            result.andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.error.subErrors").value(hasItem(startsWith(field + ": "))))
                    .andExpect(content().string(not(containsString("java."))))
                    .andExpect(content().string(not(containsString("jakarta."))));
        }
    }

    @Test
    void acceptsNinetyNights() throws Exception {
        expectAvailable("checkInDate=2026-04-01&checkOutDate=2026-06-30&roomsCount=1");
    }

    @ParameterizedTest
    @CsvSource({"page=-1, page", "page=1000001, page", "page=99999999999, page", "size=0, size", "size=51, size"})
    void rejectsInvalidPaging(String query, String field) throws Exception {
        search("Mumbai", STAY + "&roomsCount=1&" + query)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.subErrors").value(hasItem(startsWith(field + ": "))));
    }

    @ParameterizedTest
    @ValueSource(strings = {"", " ", "a\0b"})
    void rejectsInvalidCity(String city) throws Exception {
        search(city, STAY + "&roomsCount=1")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.subErrors").value(hasItem(startsWith("city: "))));
    }

    @Test
    void treatsCityAsPlainText() throws Exception {
        search("%", STAY + "&roomsCount=1").andExpect(jsonPath("$.data.totalElements").value(0));
        search("Mumbai' or '1'='1", STAY + "&roomsCount=1").andExpect(jsonPath("$.data.totalElements").value(0));
    }

    private void expectAvailable(String query) throws Exception {
        search("Mumbai", query).andExpect(jsonPath("$.data.totalElements").value(1));
        info(hotel, query).andExpect(jsonPath("$.data.rooms[0].price").isNumber());
    }

    private void expectUnavailable(String query) throws Exception {
        search("Mumbai", query).andExpect(status().isOk()).andExpect(jsonPath("$.data.totalElements").value(0));
        info(hotel, query).andExpect(status().isOk()).andExpect(jsonPath("$.data.rooms[0].price").value(nullValue()));
    }

    private ResultActions search(String city, String query) throws Exception {
        return mockMvc.perform(get("/hotels/search?" + query).param("city", city));
    }

    private ResultActions info(Long hotelId, String query) throws Exception {
        return mockMvc.perform(get("/hotels/" + hotelId + "/info?" + query));
    }

    private Long hotelWithRoom(String city, String basePrice) {
        Long id = createHotel(manager, city, false);
        createRoom(id, basePrice, 1);
        return id;
    }

    private void activate(Long hotelId) throws Exception {
        callAs(manager, PATCH, "/admin/hotels/" + hotelId + "/activate").andExpect(status().isNoContent());
    }

    private void setNight(Long room, String date, String change) {
        jdbc.update("update inventory set " + change + " where room_id = ? and date = ?::date", room, date);
    }
}
