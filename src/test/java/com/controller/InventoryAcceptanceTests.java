package com.controller;

import com.AcceptanceTest;
import com.entity.enums.Role;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.web.servlet.ResultActions;

import java.time.LocalDate;
import java.util.Collections;
import java.util.concurrent.Callable;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.http.HttpMethod.GET;
import static org.springframework.http.HttpMethod.PATCH;
import static org.springframework.http.HttpMethod.POST;
import static org.springframework.http.HttpMethod.PUT;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class InventoryAcceptanceTests extends AcceptanceTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 3, 1);

    private Long manager;
    private Long hotel;
    private Long room;

    @BeforeEach
    void createInactiveHotel() {
        clock.setDate(TODAY);
        manager = createUser("Asha", Role.HOTEL_MANAGER);
        hotel = createHotel(manager, "Mumbai", false);
        room = createRoom(hotel, "1000", 5);
    }

    @Test
    void activationCreatesOneYearOfInventoryPerRoom() throws Exception {
        Long secondRoom = createRoom(hotel, "700", 2);
        createRoom(createHotel(manager, "Pune", false), "1", 1);

        activate().andExpect(status().isNoContent());

        assertThat(jdbc.queryForObject("select active from hotels where id = ?", Boolean.class, hotel)).isTrue();
        assertThat(count("select count(*) from inventory")).isEqualTo(2 * 366);
        for (Long each : new Long[]{room, secondRoom}) {
            assertThat(jdbc.queryForMap("""
                    select min(date)::text first, max(date)::text last, count(distinct date) days,
                           sum(booked_count + reserved_count) taken, bool_or(closed) closed, min(city) city,
                           min(surge_factor) surge
                    from inventory where room_id = ?""", each))
                    .containsEntry("first", "2026-03-01")
                    .containsEntry("last", "2027-03-01")
                    .containsEntry("days", 366L)
                    .containsEntry("taken", 0L)
                    .containsEntry("closed", false)
                    .containsEntry("city", "Mumbai");
        }
        assertThat(count("select distinct total_count from inventory where room_id = " + secondRoom)).isEqualTo(2);
    }

    @Test
    void activationOnLeapDayEndsOnLastFebruaryDay() throws Exception {
        clock.setDate(LocalDate.of(2028, 2, 29));

        activate().andExpect(status().isNoContent());

        assertThat(jdbc.queryForObject("select max(date) from inventory", LocalDate.class))
                .isEqualTo(LocalDate.of(2029, 2, 28));
    }

    @Test
    void repeatedActivationChangesNothing() throws Exception {
        activate();
        jdbc.update("update inventory set booked_count = 2, closed = true where date = ?", TODAY);
        String before = inventorySnapshot();

        activate().andExpect(status().isNoContent());

        assertThat(inventorySnapshot()).isEqualTo(before);
    }

    @Test
    void simultaneousActivationsCreateInventoryOnce() throws Exception {
        CyclicBarrier start = new CyclicBarrier(6);
        Callable<Integer> activation = () -> {
            start.await();
            return activate().andReturn().getResponse().getStatus();
        };

        try (var executor = Executors.newFixedThreadPool(6)) {
            assertThat(executor.invokeAll(Collections.nCopies(6, activation)))
                    .extracting(Future::get).containsOnly(204);
        }
        assertThat(count("select count(*) from inventory")).isEqualTo(366);
    }

    @Test
    void refusesActivationByOthers() throws Exception {
        Long otherManager = createUser("Ravi", Role.HOTEL_MANAGER);

        callAs(otherManager, PATCH, "/admin/hotels/" + hotel + "/activate").andExpect(status().isForbidden());
        callAs(manager, PATCH, "/admin/hotels/999999/activate").andExpect(status().isNotFound());

        assertThat(count("select count(*) from inventory")).isZero();
    }

    @Test
    void newRoomGetsInventoryOnlyInActiveHotel() throws Exception {
        String body = """
                {"type": "Suite", "basePrice": 3000, "totalCount": 1, "capacity": 4}""";

        callAs(manager, POST, "/admin/hotels/" + hotel + "/rooms", body).andExpect(status().isCreated());
        assertThat(count("select count(*) from inventory")).isZero();

        activate();
        callAs(manager, POST, "/admin/hotels/" + hotel + "/rooms", body).andExpect(status().isCreated());
        assertThat(count("select count(*) from inventory")).isEqualTo(3 * 366);
    }

    @Test
    void listsInventoryByDate() throws Exception {
        activate();

        callAs(manager, GET, "/admin/inventory/rooms/" + room)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(366))
                .andExpect(jsonPath("$.data[0:2].date").value(contains("2026-03-01", "2026-03-02")))
                .andExpect(jsonPath("$.data[0].bookedCount").value(0))
                .andExpect(jsonPath("$.data[0].reservedCount").value(0))
                .andExpect(jsonPath("$.data[0].totalCount").value(5))
                .andExpect(jsonPath("$.data[0].surgeFactor").value(1.0))
                .andExpect(jsonPath("$.data[0].closed").value(false))
                .andExpect(jsonPath("$.data[0].price").isNumber())
                .andExpect(jsonPath("$.data[0].createdAt").isNotEmpty())
                .andExpect(jsonPath("$.data[0].updatedAt").isNotEmpty());
    }

    @Test
    void changesOnlyTheSentFieldInTheGivenRange() throws Exception {
        activate();

        patchInventory("\"startDate\": \"2026-03-02\", \"endDate\": \"2026-03-04\", \"surgeFactor\": 1.75")
                .andExpect(status().isNoContent());
        patchInventory("\"startDate\": \"2026-03-04\", \"endDate\": \"2026-03-05\", \"closed\": true")
                .andExpect(status().isNoContent());

        assertThat(jdbc.queryForList("""
                select date || ' ' || surge_factor || ' ' || closed from inventory
                where date < '2026-03-07' order by date""", String.class))
                .containsExactly("2026-03-01 1.00 false", "2026-03-02 1.75 false", "2026-03-03 1.75 false",
                        "2026-03-04 1.75 true", "2026-03-05 1.00 true", "2026-03-06 1.00 false");
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
            "\"endDate\": \"2026-03-04\", \"closed\": true | startDate",
            "\"startDate\": \"2026-03-04\", \"closed\": true | endDate",
            "\"startDate\": \"2026-02-28\", \"endDate\": \"2026-03-04\", \"closed\": true | startDate",
            "\"startDate\": \"2026-03-05\", \"endDate\": \"2026-03-04\", \"closed\": true | endDate",
            "\"startDate\": \"2026-03-01\", \"endDate\": \"2026-03-01\" | inventoryUpdateRequest",
            "\"startDate\": \"2026-03-01\", \"endDate\": \"2026-03-01\", \"surgeFactor\": 0 | surgeFactor",
            "\"startDate\": \"2026-03-01\", \"endDate\": \"2026-03-01\", \"surgeFactor\": 1.005 | surgeFactor",
            "\"startDate\": \"2026-03-01\", \"endDate\": \"2026-03-01\", \"surgeFactor\": 1000 | surgeFactor"
    })
    void rejectsInvalidInventoryUpdate(String fields, String field) throws Exception {
        activate();

        patchInventory(fields)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.subErrors").value(hasItem(startsWith(field + ": "))));
    }

    @Test
    void reportsRangeWithoutInventory() throws Exception {
        patchInventory("\"startDate\": \"2026-03-01\", \"endDate\": \"2026-03-04\", \"closed\": true")
                .andExpect(status().isNotFound());
    }

    @Test
    void protectsInventoryOfOtherManagers() throws Exception {
        activate();
        Long otherManager = createUser("Ravi", Role.HOTEL_MANAGER);
        String path = "/admin/inventory/rooms/" + room;
        String body = """
                {"startDate": "2026-03-01", "endDate": "2026-03-04", "closed": true}""";

        callAs(otherManager, GET, path).andExpect(status().isForbidden());
        callAs(otherManager, PATCH, path, body).andExpect(status().isForbidden());
        callAs(createUser("Guest"), GET, path).andExpect(status().isForbidden());
        callAs(manager, GET, "/admin/inventory/rooms/999999").andExpect(status().isNotFound());
        callAs(manager, PATCH, "/admin/inventory/rooms/999999", body).andExpect(status().isNotFound());

        assertThat(count("select count(*) from inventory where closed")).isZero();
    }

    @Test
    void refusesRoomCountBelowWhatIsSold() throws Exception {
        activate();
        jdbc.update("update inventory set booked_count = 2, reserved_count = 1 where date = '2026-06-01'");

        changeRoom(1200, 2)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error.message").value("More rooms are already booked"));

        assertThat(count("select total_count from rooms")).isEqualTo(5);
        assertThat(count("select distinct total_count from inventory")).isEqualTo(5);
    }

    @Test
    void appliesRoomCountFromTodayOn() throws Exception {
        activate();
        jdbc.update("update inventory set booked_count = 3, reserved_count = 1 where date = '2026-03-01'");
        jdbc.update("update inventory set booked_count = 2, reserved_count = 1 where date = '2026-06-01'");
        clock.setDate(LocalDate.of(2026, 3, 2));

        changeRoom(1000, 3).andExpect(status().isOk()).andExpect(jsonPath("$.data.totalCount").value(3));

        assertThat(jdbc.queryForObject("select total_count from inventory where date = '2026-03-01'", Integer.class))
                .isEqualTo(5);
        assertThat(count("select distinct total_count from inventory where date > '2026-03-01'")).isEqualTo(3);
    }

    @ParameterizedTest
    @CsvSource({"booked_count = -1", "reserved_count = -1", "'booked_count = 3, reserved_count = 3'", "total_count = -1"})
    void databaseRejectsImpossibleCounts(String change) throws Exception {
        activate();

        assertThatExceptionOfType(DataIntegrityViolationException.class)
                .isThrownBy(() -> jdbc.update("update inventory set " + change + " where date = '2026-03-01'"));
        jdbc.update("update inventory set booked_count = 3, reserved_count = 2 where date = '2026-03-01'");
    }

    private ResultActions activate() throws Exception {
        return callAs(manager, PATCH, "/admin/hotels/" + hotel + "/activate");
    }

    private ResultActions patchInventory(String fields) throws Exception {
        return callAs(manager, PATCH, "/admin/inventory/rooms/" + room, "{" + fields + "}");
    }

    private ResultActions changeRoom(int basePrice, int count) throws Exception {
        return callAs(manager, PUT, "/admin/hotels/" + hotel + "/rooms/" + room, """
                {"type": "Deluxe", "basePrice": %d, "totalCount": %d, "capacity": 2}""".formatted(basePrice, count));
    }

    private Integer count(String query) {
        return jdbc.queryForObject(query, Integer.class);
    }

    private String inventorySnapshot() {
        return jdbc.queryForObject("select string_agg(i::text, ';' order by id) from inventory i", String.class);
    }
}
