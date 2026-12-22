package com.service.impl;

import com.AcceptanceTest;
import com.entity.enums.Role;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

class InventoryHorizonJobTests extends AcceptanceTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 3, 1);

    @Autowired
    private InventoryHorizonJob job;

    private Long manager;

    @BeforeEach
    void createManager() {
        clock.setDate(TODAY);
        manager = createUser("Asha", Role.HOTEL_MANAGER);
    }

    @Test
    void addsMissingDatesOnce() {
        Long room = createRoom(createHotel(manager, "Mumbai", true), "1000", 5);
        createInventory(room, TODAY, 366, "1000");
        jdbc.update("update inventory set booked_count = 5, closed = true where date = '2026-03-04'");
        clock.setDate(TODAY.plusDays(3));

        job.extendInventory();
        job.extendInventory();

        assertThat(jdbc.queryForList("select date from inventory where date > '2027-03-01' order by date", LocalDate.class))
                .containsExactly(LocalDate.of(2027, 3, 2), LocalDate.of(2027, 3, 3), LocalDate.of(2027, 3, 4));
        assertThat(jdbc.queryForObject("select count(*) from inventory", Integer.class)).isEqualTo(369);
        assertThat(jdbc.queryForObject("select booked_count from inventory where closed", Integer.class)).isEqualTo(5);
    }

    @Test
    void skipsInactiveHotels() {
        createRoom(createHotel(manager, "Mumbai", false), "1000", 5);

        job.extendInventory();

        assertThat(jdbc.queryForObject("select count(*) from inventory", Integer.class)).isZero();
    }

    @Test
    void continuesAfterOneHotelFails() {
        Long broken = createRoom(createHotel(manager, "Mumbai", true), "1000", 5);
        Long healthy = createRoom(createHotel(manager, "Pune", true), "1000", 5);
        jdbc.execute("alter table inventory add constraint fail_one check (room_id <> " + broken + ")");
        try {
            job.extendInventory();
        } finally {
            jdbc.execute("alter table inventory drop constraint fail_one");
        }

        assertThat(jdbc.queryForList("select distinct room_id from inventory", Long.class)).containsExactly(healthy);
    }
}
