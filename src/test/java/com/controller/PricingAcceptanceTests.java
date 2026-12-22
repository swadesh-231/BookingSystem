package com.controller;

import com.AcceptanceTest;
import com.entity.enums.Role;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.http.HttpMethod.DELETE;
import static org.springframework.http.HttpMethod.PATCH;
import static org.springframework.http.HttpMethod.POST;
import static org.springframework.http.HttpMethod.PUT;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class PricingAcceptanceTests extends AcceptanceTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 3, 1);
    private static final String LATER = "2026-04-01";

    private Long manager;
    private Long hotel;
    private Long deluxe;
    private Long suite;

    @BeforeEach
    void createHotelWithTwoRooms() {
        clock.setDate(TODAY);
        manager = createUser("Asha", Role.HOTEL_MANAGER);
        hotel = createHotel(manager, "Mumbai", false);
        deluxe = createRoom(hotel, "1000", 5);
        suite = createRoom(hotel, "3000", 5);
    }

    @Test
    void pricesEveryDateOnActivation() throws Exception {
        activate();

        assertThat(price(deluxe, "2026-03-01")).isEqualTo("1150.00");
        assertThat(price(deluxe, "2026-03-07")).isEqualTo("1150.00");
        assertThat(price(deluxe, "2026-03-08")).isEqualTo("1000.00");
        assertThat(price(suite, LATER)).isEqualTo("3000.00");
        assertThat(minPrice("2026-03-01")).containsExactly("1150.00");
        assertThat(minPrice(LATER)).containsExactly("1000.00");
        assertThat(jdbc.queryForObject("select count(*) from hotel_min_prices", Integer.class)).isEqualTo(366);
    }

    @Test
    void chargesMoreOnConfiguredHoliday() throws Exception {
        activate();

        assertThat(price(deluxe, "2026-12-25")).isEqualTo("1250.00");
        assertThat(price(deluxe, "2026-12-26")).isEqualTo("1000.00");
    }

    @Test
    void repricesWhenRoomIsAddedEditedOrDeleted() throws Exception {
        activate();

        callAs(manager, POST, "/admin/hotels/" + hotel + "/rooms", room("800")).andExpect(status().isCreated());
        assertThat(minPrice(LATER)).containsExactly("800.00");
        Long single = jdbc.queryForObject("select max(id) from rooms", Long.class);

        callAs(manager, PUT, "/admin/hotels/" + hotel + "/rooms/" + single, room("900")).andExpect(status().isOk());
        assertThat(price(single, LATER)).isEqualTo("900.00");
        assertThat(minPrice(LATER)).containsExactly("900.00");

        for (Long room : List.of(single, deluxe)) {
            callAs(manager, DELETE, "/admin/hotels/" + hotel + "/rooms/" + room).andExpect(status().isNoContent());
        }
        assertThat(minPrice(LATER)).containsExactly("3000.00");

        callAs(manager, DELETE, "/admin/hotels/" + hotel + "/rooms/" + suite).andExpect(status().isNoContent());
        assertThat(minPrice(LATER)).isEmpty();
    }

    @Test
    void repricesWhenSurgeFactorChanges() throws Exception {
        activate();

        patchInventory(deluxe, "\"surgeFactor\": 1.5");

        assertThat(price(deluxe, LATER)).isEqualTo("1500.00");
        assertThat(minPrice(LATER)).containsExactly("1500.00");
        assertThat(minPrice("2026-04-02")).containsExactly("1000.00");
    }

    @Test
    void minimumPriceIgnoresClosedRooms() throws Exception {
        activate();

        patchInventory(deluxe, "\"closed\": true");
        assertThat(minPrice(LATER)).containsExactly("3000.00");

        patchInventory(suite, "\"closed\": true");
        assertThat(minPrice(LATER)).isEmpty();

        patchInventory(deluxe, "\"closed\": false");
        assertThat(minPrice(LATER)).containsExactly("1000.00");
    }

    @Test
    void storesTheHighestPossiblePrice() throws Exception {
        activate();
        callAs(manager, PUT, "/admin/hotels/" + hotel + "/rooms/" + deluxe, room("99999999.99"))
                .andExpect(status().isOk());

        callAs(manager, PATCH, "/admin/inventory/rooms/" + deluxe, """
                {"startDate": "2026-03-01", "endDate": "2026-03-01", "surgeFactor": 999.99}""")
                .andExpect(status().isNoContent());

        assertThat(price(deluxe, "2026-03-01")).isEqualTo("114998849988.50");
    }

    private void activate() throws Exception {
        callAs(manager, PATCH, "/admin/hotels/" + hotel + "/activate").andExpect(status().isNoContent());
    }

    private void patchInventory(Long room, String change) throws Exception {
        callAs(manager, PATCH, "/admin/inventory/rooms/" + room,
                "{\"startDate\": \"%s\", \"endDate\": \"%s\", %s}".formatted(LATER, LATER, change))
                .andExpect(status().isNoContent());
    }

    private String room(String basePrice) {
        return """
                {"type": "Single", "basePrice": %s, "totalCount": 5, "capacity": 1}""".formatted(basePrice);
    }

    private String price(Long room, String date) {
        return jdbc.queryForObject("select price::text from inventory where room_id = ? and date = ?::date",
                String.class, room, date);
    }

    private List<String> minPrice(String date) {
        return jdbc.queryForList("select price::text from hotel_min_prices where hotel_id = ? and date = ?::date",
                String.class, hotel, date);
    }
}
