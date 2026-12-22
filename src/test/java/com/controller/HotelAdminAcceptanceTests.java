package com.controller;

import com.AcceptanceTest;
import com.entity.enums.BookingStatus;
import com.entity.enums.Role;
import com.jayway.jsonpath.JsonPath;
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

class HotelAdminAcceptanceTests extends AcceptanceTest {

    private static final String SEA_VIEW = """
            {"name": "Sea View", "city": "Mumbai", "photos": ["front.jpg", "lobby.jpg"], "amenities": ["wifi"],
             "contactInfo": {"address": "1 Marine Drive", "phoneNumber": "+91 22 1234", "email": "hi@seaview.example",
                             "location": "18.94,72.82"}}""";

    private Long manager;
    private Long otherManager;

    @BeforeEach
    void createManagers() {
        manager = createUser("Asha", Role.HOTEL_MANAGER);
        otherManager = createUser("Ravi", Role.HOTEL_MANAGER);
    }

    @Test
    void createsInactiveHotelOwnedByCaller() throws Exception {
        callAs(manager, POST, "/admin/hotels", SEA_VIEW)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.id").isNumber())
                .andExpect(jsonPath("$.data.name").value("Sea View"))
                .andExpect(jsonPath("$.data.city").value("Mumbai"))
                .andExpect(jsonPath("$.data.photos").value(contains("front.jpg", "lobby.jpg")))
                .andExpect(jsonPath("$.data.amenities").value(contains("wifi")))
                .andExpect(jsonPath("$.data.contactInfo.address").value("1 Marine Drive"))
                .andExpect(jsonPath("$.data.contactInfo.phoneNumber").value("+91 22 1234"))
                .andExpect(jsonPath("$.data.contactInfo.email").value("hi@seaview.example"))
                .andExpect(jsonPath("$.data.contactInfo.location").value("18.94,72.82"))
                .andExpect(jsonPath("$.data.active").value(false))
                .andExpect(jsonPath("$.data.owner").doesNotExist());

        assertThat(jdbc.queryForObject("select owner_id from hotels", Long.class)).isEqualTo(manager);
    }

    @Test
    void ignoresIdOwnerAndActiveSentByClient() throws Exception {
        Long existing = createHotel(otherManager, "Delhi", false);
        String body = """
                {"id": %d, "owner": {"id": %d}, "active": true, "name": "Mine", "city": "Pune", "contactInfo": {}}"""
                .formatted(existing, otherManager);

        Long created = createThroughApi(body);
        callAs(manager, PUT, "/admin/hotels/" + created, body)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.id").value(created))
                .andExpect(jsonPath("$.data.active").value(false));

        assertThat(jdbc.queryForMap("select owner_id, active, name from hotels where id = ?", created))
                .containsEntry("owner_id", manager).containsEntry("active", false).containsEntry("name", "Mine");
        assertThat(jdbc.queryForObject("select name from hotels where id = ?", String.class, existing))
                .isEqualTo("Sea View");
    }

    @Test
    void answersEmptyListsAndContactForMissingOptionalFields() throws Exception {
        Long hotel = createThroughApi("{\"name\": \"Plain\", \"city\": \"Pune\", \"contactInfo\": {}}");

        callAs(manager, GET, "/admin/hotels/" + hotel)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.photos").isEmpty())
                .andExpect(jsonPath("$.data.photos").isArray())
                .andExpect(jsonPath("$.data.amenities").isArray())
                .andExpect(jsonPath("$.data.contactInfo").isMap());
    }

    @Test
    void listsOnlyOwnHotels() throws Exception {
        Long first = createHotel(manager, "Mumbai", false);
        createHotel(otherManager, "Mumbai", true);
        Long second = createHotel(manager, "Delhi", true);

        callAs(manager, GET, "/admin/hotels")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[*].id").value(contains(first.intValue(), second.intValue())));
    }

    @Test
    void replacesHotelDetails() throws Exception {
        Long hotel = createThroughApi(SEA_VIEW);

        callAs(manager, PUT, "/admin/hotels/" + hotel, """
                {"name": "Hill View", "city": "Pune", "contactInfo": {"address": "2 Hill Road"}}""")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.name").value("Hill View"));

        callAs(manager, GET, "/admin/hotels/" + hotel)
                .andExpect(jsonPath("$.data.name").value("Hill View"))
                .andExpect(jsonPath("$.data.city").value("Pune"))
                .andExpect(jsonPath("$.data.photos").isEmpty())
                .andExpect(jsonPath("$.data.contactInfo.address").value("2 Hill Road"))
                .andExpect(jsonPath("$.data.contactInfo.email").isEmpty());
    }

    @Test
    void copiesNewCityToInventoryOfThatHotelOnly() throws Exception {
        Long hotel = createHotel(manager, "Mumbai", true);
        Long otherHotel = createHotel(manager, "Mumbai", true);
        createInventory(createRoom(hotel, "1000", 2), LocalDate.now(clock), 3, "1000");
        createInventory(createRoom(otherHotel, "1000", 2), LocalDate.now(clock), 1, "1000");

        callAs(manager, PUT, "/admin/hotels/" + hotel,
                "{\"name\": \"Sea View\", \"city\": \"Pune\", \"contactInfo\": {}}").andExpect(status().isOk());

        assertThat(jdbc.queryForList("select city from inventory where hotel_id = ?", String.class, hotel))
                .containsExactly("Pune", "Pune", "Pune");
        assertThat(jdbc.queryForList("select city from inventory where hotel_id = ?", String.class, otherHotel))
                .containsExactly("Mumbai");
    }

    @Test
    void deletesHotelWithEverythingThatDependsOnIt() throws Exception {
        Long hotel = hotelWithInventory();
        Long kept = createHotel(manager, "Pune", true);

        callAs(manager, DELETE, "/admin/hotels/" + hotel).andExpect(status().isNoContent());

        assertThat(jdbc.queryForList("select id from hotels", Long.class)).containsExactly(kept);
        for (String table : new String[]{"rooms", "inventory", "hotel_min_prices"}) {
            assertThat(rowsIn(table)).as(table).isZero();
        }
    }

    @Test
    void keepsEverythingWhenHotelHasBooking() throws Exception {
        Long hotel = hotelWithInventory();
        Long room = jdbc.queryForObject("select id from rooms where hotel_id = ?", Long.class, hotel);
        LocalDate today = LocalDate.now(clock);
        createBooking(otherManager, room, BookingStatus.EXPIRED, today, today.plusDays(1), 1);

        callAs(manager, DELETE, "/admin/hotels/" + hotel)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error.message").value("Hotel has bookings"));

        assertThat(rowsIn("hotels")).isEqualTo(1);
        assertThat(rowsIn("rooms")).isEqualTo(1);
        assertThat(rowsIn("inventory")).isEqualTo(3);
        assertThat(rowsIn("hotel_min_prices")).isEqualTo(1);
    }

    @Test
    void refusesOtherManagers() throws Exception {
        Long hotel = createHotel(manager, "Mumbai", true);

        callAs(otherManager, GET, "/admin/hotels/" + hotel).andExpect(status().isForbidden());
        callAs(otherManager, PUT, "/admin/hotels/" + hotel, SEA_VIEW).andExpect(status().isForbidden());
        callAs(otherManager, DELETE, "/admin/hotels/" + hotel).andExpect(status().isForbidden());

        assertThat(rowsIn("hotels")).isEqualTo(1);
    }

    @Test
    void refusesUsersWithoutManagerRole() throws Exception {
        callAs(createUser("Guest"), POST, "/admin/hotels", SEA_VIEW).andExpect(status().isForbidden());

        assertThat(rowsIn("hotels")).isZero();
    }

    @Test
    void answersNotFoundForUnknownHotel() throws Exception {
        callAs(manager, GET, "/admin/hotels/999999").andExpect(status().isNotFound());
        callAs(manager, PUT, "/admin/hotels/999999", SEA_VIEW).andExpect(status().isNotFound());
        callAs(manager, DELETE, "/admin/hotels/999999").andExpect(status().isNotFound());
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
            "{\"city\": \"Pune\", \"contactInfo\": {}} | name",
            "{\"name\": \"A\", \"contactInfo\": {}} | city",
            "{\"name\": \"A\", \"city\": \" \", \"contactInfo\": {}} | city",
            "{\"name\": \"A\", \"city\": \"Pune\"} | contactInfo",
            "{\"name\": \"A\", \"city\": \"Pu\\u0000ne\", \"contactInfo\": {}} | city",
            "{\"name\": \"A\", \"city\": \"Pune\", \"contactInfo\": {\"email\": \"nope\"}} | contactInfo.email",
            "{\"name\": \"A\", \"city\": \"Pune\", \"contactInfo\": {\"address\": \"\\u0000\"}} | contactInfo.address",
            "{\"name\": \"A\", \"city\": \"Pune\", \"contactInfo\": {\"phoneNumber\": \"123456789012345678901\"}} | contactInfo.phoneNumber",
            "{\"name\": \"A\", \"city\": \"Pune\", \"contactInfo\": {}, \"photos\": [\"ok\", \"\"]} | photos[1]",
            "{\"name\": \"A\", \"city\": \"Pune\", \"contactInfo\": {}, \"amenities\": [null]} | amenities[0]",
            "{\"name\": \"A\", \"city\": \"Pune\", \"contactInfo\": {}, \"amenities\": [\"a\\u0000\"]} | amenities[0]"
    })
    void rejectsInvalidHotel(String body, String field) throws Exception {
        callAs(manager, POST, "/admin/hotels", body)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.subErrors").value(hasItem(startsWith(field + ": "))));

        assertThat(rowsIn("hotels")).isZero();
    }

    @Test
    void limitsCityToItsColumn() throws Exception {
        String body = "{\"name\": \"A\", \"city\": \"%s\", \"contactInfo\": {}}";

        callAs(manager, POST, "/admin/hotels", body.formatted("x".repeat(101))).andExpect(status().isBadRequest());
        callAs(manager, POST, "/admin/hotels", body.formatted("x".repeat(100))).andExpect(status().isCreated());
    }

    private Long hotelWithInventory() {
        Long hotel = createHotel(manager, "Mumbai", true);
        createInventory(createRoom(hotel, "1000", 2), LocalDate.now(clock), 3, "1000");
        jdbc.update("""
                insert into hotel_min_prices (hotel_id, date, price, created_at, updated_at)
                values (?, current_date, 1000, now(), now())""", hotel);
        return hotel;
    }

    private Long createThroughApi(String body) throws Exception {
        String response = callAs(manager, POST, "/admin/hotels", body)
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.<Number>read(response, "$.data.id").longValue();
    }

    private Integer rowsIn(String table) {
        return jdbc.queryForObject("select count(*) from " + table, Integer.class);
    }
}
