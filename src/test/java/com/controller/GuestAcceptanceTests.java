package com.controller;

import com.AcceptanceTest;
import com.entity.enums.BookingStatus;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.dao.DataIntegrityViolationException;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.http.HttpMethod.DELETE;
import static org.springframework.http.HttpMethod.GET;
import static org.springframework.http.HttpMethod.POST;
import static org.springframework.http.HttpMethod.PUT;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class GuestAcceptanceTests extends AcceptanceTest {

    private static final String MEERA = """
            {"name": "Meera", "gender": "FEMALE", "dateOfBirth": "1985-03-04"}""";

    private Long asha;
    private Long ravi;

    @BeforeEach
    void createUsers() {
        asha = createUser("Asha");
        ravi = createUser("Ravi");
    }

    @Test
    void addsGuestToOwnList() throws Exception {
        callAs(asha, POST, "/users/guests", MEERA)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.id").isNumber())
                .andExpect(jsonPath("$.data.name").value("Meera"))
                .andExpect(jsonPath("$.data.gender").value("FEMALE"))
                .andExpect(jsonPath("$.data.dateOfBirth").value("1985-03-04"))
                .andExpect(jsonPath("$.data.user").doesNotExist());
    }

    @Test
    void listsOnlyOwnGuestsInCreationOrder() throws Exception {
        addGuest(asha, "{\"name\": \"Zoya\"}");
        addGuest(ravi, "{\"name\": \"Hidden\"}");
        addGuest(asha, "{\"name\": \"Arun\"}");

        callAs(asha, GET, "/users/guests")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[*].name").value(contains("Zoya", "Arun")));
        callAs(createUser("Empty"), GET, "/users/guests").andExpect(jsonPath("$.data").isEmpty());
    }

    @Test
    void ignoresIdSentWhenCreating() throws Exception {
        Long meera = addGuest(ravi, MEERA);

        Long created = addGuest(asha, "{\"id\": %d, \"name\": \"Intruder\"}".formatted(meera));

        assertThat(created).isNotEqualTo(meera);
        assertThat(jdbc.queryForMap("select name, user_id from guests where id = ?", meera))
                .containsEntry("name", "Meera").containsEntry("user_id", ravi);
    }

    @Test
    void replacesOwnGuest() throws Exception {
        Long meera = addGuest(asha, MEERA);

        callAs(asha, PUT, "/users/guests/" + meera, "{\"id\": 999, \"name\": \"Meera Rao\"}")
                .andExpect(status().isNoContent());

        assertThat(jdbc.queryForMap("select name, gender, date_of_birth, user_id from guests where id = ?", meera))
                .containsEntry("name", "Meera Rao")
                .containsEntry("gender", null)
                .containsEntry("date_of_birth", null)
                .containsEntry("user_id", asha);
    }

    @Test
    void deletesOwnGuest() throws Exception {
        Long meera = addGuest(asha, MEERA);

        callAs(asha, DELETE, "/users/guests/" + meera).andExpect(status().isNoContent());

        assertThat(guestCount()).isZero();
        callAs(asha, DELETE, "/users/guests/" + meera).andExpect(status().isNotFound());
    }

    @Test
    void refusesGuestsOfOtherUsers() throws Exception {
        Long meera = addGuest(ravi, MEERA);

        callAs(asha, PUT, "/users/guests/" + meera, "{\"name\": \"Mine\"}").andExpect(status().isForbidden());
        callAs(asha, DELETE, "/users/guests/" + meera).andExpect(status().isForbidden());

        assertThat(jdbc.queryForObject("select name from guests where id = ?", String.class, meera)).isEqualTo("Meera");
    }

    @Test
    void answersNotFoundForUnknownGuest() throws Exception {
        callAs(asha, PUT, "/users/guests/999999", MEERA)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error.status").value("NOT_FOUND"));
        callAs(asha, DELETE, "/users/guests/999999").andExpect(status().isNotFound());
        callAs(asha, DELETE, "/users/guests/abc").andExpect(status().isBadRequest());
    }

    @Test
    void keepsGuestWhoIsOnBooking() throws Exception {
        Long meera = addGuest(asha, MEERA);
        Long room = createRoom(createHotel(ravi, "Mumbai", true), "1000", 1);
        LocalDate today = LocalDate.now(clock);
        Long booking = createBooking(asha, room, BookingStatus.CANCELLED, today, today.plusDays(1), 1);
        jdbc.update("insert into booking_guests (booking_id, guest_id) values (?, ?)", booking, meera);

        callAs(asha, DELETE, "/users/guests/" + meera)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error.message").value("Guest is on a booking"));

        assertThat(guestCount()).isEqualTo(1);
    }

    @ParameterizedTest
    @CsvSource({
            "'{}', name",
            "'{\"name\": \"\"}', name",
            "'{\"name\": \"a\\u0000b\"}', name",
            "'{\"name\": \"Meera\", \"dateOfBirth\": \"2026-12-23\"}', dateOfBirth"
    })
    void rejectsInvalidGuest(String body, String field) throws Exception {
        clock.setDate(LocalDate.of(2026, 12, 23));

        callAs(asha, POST, "/users/guests", body)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.subErrors").value(hasItem(startsWith(field + ": "))));

        assertThat(guestCount()).isZero();
    }

    @Test
    void limitsNameToItsColumn() throws Exception {
        callAs(asha, POST, "/users/guests", "{\"name\": \"" + "x".repeat(151) + "\"}").andExpect(status().isBadRequest());
        callAs(asha, POST, "/users/guests", "{\"name\": \"" + "x".repeat(150) + "\"}").andExpect(status().isCreated());
    }

    @Test
    void requiresLogin() throws Exception {
        mockMvc.perform(request(GET, "/users/guests")).andExpect(status().isUnauthorized());
        mockMvc.perform(request(DELETE, "/users/guests/1")).andExpect(status().isUnauthorized());
    }

    @Test
    void databaseRequiresAnOwner() {
        assertThatExceptionOfType(DataIntegrityViolationException.class).isThrownBy(() -> jdbc.update(
                "insert into guests (name, created_at, updated_at) values ('Nobody', now(), now())"));
    }

    private Long addGuest(Long userId, String body) throws Exception {
        String response = callAs(userId, POST, "/users/guests", body)
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.<Number>read(response, "$.data.id").longValue();
    }

    private Integer guestCount() {
        return jdbc.queryForObject("select count(*) from guests", Integer.class);
    }
}
