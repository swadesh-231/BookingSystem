package com.config;

import com.AcceptanceTest;
import com.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.ResultActions;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class DataInitializerTests extends AcceptanceTest {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Test
    void createsManagerWhoCanLogIn() throws Exception {
        initialize(" Manager@Example.com ", "manager-password");

        assertThat(jdbc.queryForList("select email from users", String.class)).containsExactly("manager@example.com");
        assertThat(jdbc.queryForList("select role from user_roles", String.class))
                .containsExactlyInAnyOrder("GUEST", "HOTEL_MANAGER");
        logIn("manager-password").andExpect(status().isOk());
    }

    @Test
    void keepsExistingAccountOnRestart() throws Exception {
        initialize("manager@example.com", "manager-password");

        initialize("MANAGER@example.com", "another-password");

        assertThat(jdbc.queryForObject("select count(*) from users", Integer.class)).isEqualTo(1);
        logIn("manager-password").andExpect(status().isOk());
        logIn("another-password").andExpect(status().isUnauthorized());
    }

    @Test
    void doesNotPromoteSomeoneWhoRegisteredTheAddressFirst() throws Exception {
        createUser("Manager");

        initialize("manager@example.com", "manager-password");

        assertThat(jdbc.queryForList("select role from user_roles", String.class)).containsExactly("GUEST");
    }

    @Test
    void createsNobodyWithoutConfiguration() throws Exception {
        initialize("", "");
        initialize(null, null);

        assertThat(jdbc.queryForObject("select count(*) from users", Integer.class)).isZero();
    }

    @ParameterizedTest
    @CsvSource({"manager@example.com,", ", manager-password", "manager@example.com, short"})
    void refusesIncompleteOrWeakConfiguration(String email, String password) {
        assertThatIllegalArgumentException().isThrownBy(() -> new HotelManagerProperties(email, password))
                .withMessageStartingWith("app.hotel-manager");
    }

    @Test
    void hidesThePasswordInLogs() {
        assertThat(new HotelManagerProperties("manager@example.com", "manager-password").toString())
                .doesNotContain("manager-password");
    }

    private void initialize(String email, String password) throws Exception {
        new DataInitializer().createHotelManager(userRepository, passwordEncoder,
                new HotelManagerProperties(email, password)).run();
    }

    private ResultActions logIn(String password) throws Exception {
        return mockMvc.perform(post("/auth/login").contentType(MediaType.APPLICATION_JSON).content("""
                {"email": "manager@example.com", "password": "%s"}""".formatted(password)));
    }
}
