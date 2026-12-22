package com.controller;

import com.BookingFixture;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.http.HttpMethod;

import static org.springframework.http.HttpMethod.GET;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class ExtremeInputAcceptanceTests extends BookingFixture {

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
            "PATCH | /users/profile | {\"dateOfBirth\": \"-999999999-01-01\"}",
            "PATCH | /users/profile | {\"dateOfBirth\": \"-9000-01-01\"}",
            "POST | /users/guests | {\"name\": \"A\", \"dateOfBirth\": \"-9000-01-01\"}",
            "POST | /bookings/init | {\"hotelId\": 1, \"roomId\": 1, \"roomsCount\": 1, \"checkInDate\": \"+999999999-01-01\", \"checkOutDate\": \"+999999999-01-02\"}",
            "PATCH | /admin/inventory/rooms/ROOM | {\"startDate\": \"2026-03-01\", \"endDate\": \"+999999999-12-31\", \"closed\": true}",
            "GET | /hotels/search?city=Mumbai&roomsCount=1&checkInDate=%2B999999999-01-01&checkOutDate=%2B999999999-01-02 |"
    })
    void rejectsDatesTheDatabaseCannotHold(HttpMethod method, String path, String body) throws Exception {
        callAs(manager, method, path.replace("ROOM", room.toString()), body).andExpect(status().isBadRequest());
    }

    @Test
    void rejectsNumbersThatDoNotFit() throws Exception {
        callAs(manager, GET, "/admin/hotels/99999999999999999999").andExpect(status().isBadRequest());
        callAs(manager, HttpMethod.POST, "/admin/hotels/" + hotel + "/rooms", """
                {"type": "A", "basePrice": 1e999999999, "totalCount": 1, "capacity": 1}""").andExpect(status().isBadRequest());
        callAs(manager, HttpMethod.POST, "/admin/hotels/" + hotel + "/rooms", """
                {"type": "A", "basePrice": 1, "totalCount": 1.5, "capacity": 99999999999}""").andExpect(status().isBadRequest());
    }
}
