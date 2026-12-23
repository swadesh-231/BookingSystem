package com.controller;

import com.AcceptanceTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.http.HttpMethod.GET;
import static org.springframework.http.HttpMethod.PATCH;
import static org.springframework.http.HttpMethod.POST;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class UserAcceptanceTests extends AcceptanceTest {

    private Long asha;

    @BeforeEach
    void createUsers() {
        createUser("Ravi");
        asha = createUser("Asha");
        jdbc.update("update users set gender = 'FEMALE', date_of_birth = '1990-05-04' where id = ?", asha);
    }

    @Test
    void returnsOwnProfileWithoutPassword() throws Exception {
        callAs(asha, GET, "/users/profile")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.id").value(asha))
                .andExpect(jsonPath("$.data.name").value("Asha"))
                .andExpect(jsonPath("$.data.email").value("asha@example.com"))
                .andExpect(jsonPath("$.data.gender").value("FEMALE"))
                .andExpect(jsonPath("$.data.dateOfBirth").value("1990-05-04"))
                .andExpect(content().string(not(containsString("password"))));
    }

    @Test
    void changesOnlyTheFieldsThatAreSent() throws Exception {
        callAs(asha, PATCH, "/users/profile", """
                {"gender": "OTHER"}""").andExpect(status().isNoContent());

        expectProfile("Asha", "OTHER", "1990-05-04");

        callAs(asha, PATCH, "/users/profile", """
                {"name": "Asha Rao", "dateOfBirth": "1991-01-02"}""").andExpect(status().isNoContent());

        expectProfile("Asha Rao", "OTHER", "1991-01-02");
        assertThat(jdbc.queryForObject("select name from users where email = 'ravi@example.com'", String.class))
                .isEqualTo("Ravi");
    }

    @Test
    void ignoresFieldsThatCannotBeChanged() throws Exception {
        callAs(asha, PATCH, "/users/profile", """
                {"id": 1, "email": "x@example.com", "password": "changed", "roles": ["HOTEL_MANAGER"]}""")
                .andExpect(status().isNoContent());

        assertThat(jdbc.queryForMap("select email, password from users where id = ?", asha))
                .containsEntry("email", "asha@example.com")
                .containsEntry("password", "hash");
        assertThat(rolesOf(asha)).containsExactly("GUEST");
    }

    @ParameterizedTest
    @CsvSource({
            "'{\"name\": \" \"}', name",
            "'{\"name\": \"a\\u0000b\"}', name",
            "'{\"dateOfBirth\": \"2026-12-24\"}', dateOfBirth",
            "'{\"dateOfBirth\": \"2026-12-23\"}', dateOfBirth"
    })
    void rejectsInvalidProfileFields(String body, String field) throws Exception {
        clock.setDate(LocalDate.of(2026, 12, 23));

        callAs(asha, PATCH, "/users/profile", body)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.subErrors").value(hasItem(startsWith(field + ": "))));

        expectProfile("Asha", "FEMALE", "1990-05-04");
    }

    @Test
    void rejectsNameLongerThanItsColumn() throws Exception {
        callAs(asha, PATCH, "/users/profile", "{\"name\": \"" + "x".repeat(256) + "\"}")
                .andExpect(status().isBadRequest());
        callAs(asha, PATCH, "/users/profile", "{\"name\": \"" + "x".repeat(255) + "\"}")
                .andExpect(status().isNoContent());
    }

    @ParameterizedTest
    @ValueSource(strings = {"{\"gender\": \"UNKNOWN\"}", "{\"dateOfBirth\": \"2000-02-30\"}", "{", "null", "[]"})
    void rejectsUnreadableProfile(String body) throws Exception {
        callAs(asha, PATCH, "/users/profile", body)
                .andExpect(status().isBadRequest())
                .andExpect(content().string(not(containsString("com."))));
    }

    @Test
    void requiresLogin() throws Exception {
        mockMvc.perform(request(PATCH, "/users/profile")).andExpect(status().isUnauthorized());
    }

    @Test
    void offersNoWayToBecomeManager() throws Exception {
        callAs(asha, POST, "/users/hotel-manager").andExpect(status().isNotFound());
        callAs(asha, PATCH, "/users/profile", "{\"roles\": [\"HOTEL_MANAGER\"]}").andExpect(status().isNoContent());

        callAs(asha, GET, "/admin/hotels").andExpect(status().isForbidden());
        assertThat(rolesOf(asha)).containsExactly("GUEST");
    }

    private void expectProfile(String name, String gender, String dateOfBirth) throws Exception {
        callAs(asha, GET, "/users/profile")
                .andExpect(jsonPath("$.data.name").value(name))
                .andExpect(jsonPath("$.data.gender").value(gender))
                .andExpect(jsonPath("$.data.dateOfBirth").value(dateOfBirth));
    }

    private List<String> rolesOf(Long userId) {
        return jdbc.queryForList("select role from user_roles where user_id = ?", String.class, userId);
    }
}
