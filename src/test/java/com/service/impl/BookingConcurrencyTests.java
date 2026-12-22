package com.service.impl;

import com.BookingFixture;
import org.junit.jupiter.api.RepeatedTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.http.HttpMethod.DELETE;
import static org.springframework.http.HttpMethod.PATCH;

class BookingConcurrencyTests extends BookingFixture {

    @Autowired
    private PriceRefreshJob priceRefreshJob;

    @Test
    void sellsTheLastRoomOnce() throws Exception {
        jdbc.update("update inventory set total_count = 1");

        List<Integer> statuses = race(Collections.nCopies(8, () -> reserveStatus(CHECK_IN, 2, 1)));

        assertThat(statuses).containsOnly(200, 409).containsOnlyOnce(200);
        assertThat(counts()).containsExactly("2026-04-01 reserved 1 booked 0", "2026-04-02 reserved 1 booked 0");
        expectCountsToMatchBookings();
    }

    @Test
    void neverOversellsOverlappingStays() throws Exception {
        List<Callable<Integer>> stays = new ArrayList<>();
        for (int i = 0; i < 16; i++) {
            LocalDate checkIn = CHECK_IN.plusDays(i % 4);
            int nights = 1 + i % 5;
            stays.add(() -> reserveStatus(checkIn, nights, 2));
        }

        assertThat(race(stays)).containsOnly(200, 409);

        assertThat(jdbc.queryForObject("select max(reserved_count) from inventory", Integer.class)).isEqualTo(4);
        expectCountsToMatchBookings();
    }

    @RepeatedTest(3)
    void keepsReservationsWhilePricesAndCityChange() throws Exception {
        List<Callable<Integer>> calls = new ArrayList<>(Collections.nCopies(5, () -> reserveStatus(CHECK_IN, 20, 1)));
        calls.addAll(Collections.nCopies(3, () -> {
            priceRefreshJob.refreshPrices();
            return 200;
        }));
        calls.add(() -> callAs(manager, PATCH, "/admin/inventory/rooms/" + room, """
                {"startDate": "2026-04-01", "endDate": "2026-05-01", "surgeFactor": 2}""")
                .andReturn().getResponse().getStatus());
        jdbc.update("update inventory set price = 1");

        assertThat(race(calls)).containsOnly(200, 204);

        assertThat(jdbc.queryForObject("select sum(reserved_count) from inventory", Integer.class)).isEqualTo(5 * 20);
        assertThat(jdbc.queryForObject("select price::text from inventory where date = '2026-04-10'", String.class))
                .isEqualTo("2000.00");
        expectCountsToMatchBookings();
    }

    @RepeatedTest(3)
    void eitherDeletesTheHotelOrKeepsTheBooking() throws Exception {
        List<Integer> statuses = race(List.of(
                () -> reserveStatus(CHECK_IN, 3, 1),
                () -> callAs(manager, DELETE, "/admin/hotels/" + hotel).andReturn().getResponse().getStatus()));

        assertThat(statuses).isIn(List.of(200, 409), List.of(409, 204), List.of(404, 204));
        expectCountsToMatchBookings();
    }

    @RepeatedTest(3)
    void eitherDeletesTheGuestOrKeepsThemOnTheBooking() throws Exception {
        Long booking = reserved(asha, 1, 1);
        Long meera = addGuest(asha, "Meera");

        List<Integer> statuses = race(List.of(
                () -> addGuests(asha, booking, List.of(meera)).andReturn().getResponse().getStatus(),
                () -> callAs(asha, DELETE, "/users/guests/" + meera).andReturn().getResponse().getStatus()));

        assertThat(statuses).isIn(List.of(200, 409), List.of(404, 204));
    }

    @Test
    void addsGuestsOnceWhenRequestsRace() throws Exception {
        Long booking = reserved(asha, 1, 1);
        Long meera = addGuest(asha, "Meera");

        assertThat(race(Collections.nCopies(6,
                () -> addGuests(asha, booking, List.of(meera)).andReturn().getResponse().getStatus())))
                .containsOnly(200, 409).containsOnlyOnce(200);
    }

    private int reserveStatus(LocalDate checkIn, int nights, int roomsCount) throws Exception {
        return reserve(asha, checkIn, checkIn.plusDays(nights), roomsCount).andReturn().getResponse().getStatus();
    }

    private List<Integer> race(List<Callable<Integer>> calls) throws Exception {
        CyclicBarrier start = new CyclicBarrier(calls.size());
        List<Callable<Integer>> together = calls.stream().<Callable<Integer>>map(call -> () -> {
            start.await();
            return call.call();
        }).toList();
        List<Integer> results = new ArrayList<>();
        try (var executor = Executors.newFixedThreadPool(calls.size())) {
            for (Future<Integer> result : executor.invokeAll(together)) {
                results.add(result.get());
            }
        }
        return results;
    }
}
