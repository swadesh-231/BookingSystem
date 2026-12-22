package com.service.impl;

import com.AcceptanceTest;
import com.entity.enums.Role;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

class PriceRefreshJobTests extends AcceptanceTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 3, 1);
    private static final LocalDate LATER = TODAY.plusDays(20);

    @Autowired
    private PriceRefreshJob job;

    private Long hotel;
    private Long room;

    @BeforeEach
    void createActiveHotel() {
        clock.setDate(TODAY);
        hotel = createHotel(createUser("Asha", Role.HOTEL_MANAGER), "Mumbai", true);
        room = createRoom(hotel, "1000", 10);
        createInventory(room, TODAY.minusDays(1), 30, "1");
    }

    @Test
    void followsOccupancyAndPassingTime() {
        jdbc.update("update inventory set booked_count = 9 where date = ?", LATER);

        job.refreshPrices();

        assertThat(price(LATER)).isEqualTo("1200.00");
        assertThat(price(TODAY.plusDays(8))).isEqualTo("1000.00");

        clock.setDate(TODAY.plusDays(2));
        job.refreshPrices();

        assertThat(price(TODAY.plusDays(8))).isEqualTo("1150.00");
        assertThat(jdbc.queryForObject("select price::text from hotel_min_prices where date = ?", String.class, LATER))
                .isEqualTo("1200.00");
    }

    @Test
    void leavesPastDatesAndCountsAlone() {
        jdbc.update("update inventory set booked_count = 1, reserved_count = 2");

        job.refreshPrices();

        assertThat(price(TODAY.minusDays(1))).isEqualTo("1.00");
        assertThat(jdbc.queryForList("select distinct booked_count || '/' || reserved_count from inventory", String.class))
                .containsExactly("1/2");
        assertThat(jdbc.queryForObject("select min(date) from hotel_min_prices", LocalDate.class)).isEqualTo(TODAY);
    }

    @Test
    void doesNotTouchRowsWhosePriceIsUnchanged() {
        job.refreshPrices();
        String before = snapshot();

        job.refreshPrices();

        assertThat(snapshot()).isEqualTo(before);
    }

    @Test
    void continuesAfterOneHotelFails() {
        Long healthyHotel = createHotel(createUser("Ravi", Role.HOTEL_MANAGER), "Pune", true);
        Long healthyRoom = createRoom(healthyHotel, "500", 10);
        createInventory(healthyRoom, LATER, 1, "1");
        jdbc.execute("alter table inventory add constraint fail_one check (room_id <> " + room + " or price <> 1000) not valid");
        try {
            job.refreshPrices();
        } finally {
            jdbc.execute("alter table inventory drop constraint fail_one");
        }

        assertThat(price(LATER)).isEqualTo("1.00");
        assertThat(jdbc.queryForObject("select price::text from inventory where room_id = ?", String.class, healthyRoom))
                .isEqualTo("500.00");
    }

    private String price(LocalDate date) {
        return jdbc.queryForObject("select price::text from inventory where room_id = ? and date = ?",
                String.class, room, date);
    }

    private String snapshot() {
        return jdbc.queryForObject("""
                select (select string_agg(i::text, ';' order by id) from inventory i)
                    || (select string_agg(p::text, ';' order by id) from hotel_min_prices p)""", String.class);
    }
}
