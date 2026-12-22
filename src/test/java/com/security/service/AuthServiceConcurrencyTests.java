package com.security.service;

import com.AcceptanceTest;
import com.dto.auth.SignUpRequest;
import com.exception.ConflictException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.Collections;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.assertj.core.api.Assertions.assertThat;

class AuthServiceConcurrencyTests extends AcceptanceTest {

    private static final int ATTEMPTS = 8;

    @Autowired
    private AuthService authService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @AfterEach
    void removeCommittedUsers() {
        jdbcTemplate.update("delete from user_roles where user_id in (select id from users where lower(email) = 'race@example.com')");
        jdbcTemplate.update("delete from users where lower(email) = 'race@example.com'");
    }

    @Test
    void createsOneUserWhenSignUpsRace() throws Exception {
        CyclicBarrier start = new CyclicBarrier(ATTEMPTS);
        Callable<String> signUp = () -> {
            start.await();
            try {
                authService.signUp(new SignUpRequest("Asha", "race@example.com", "correct-horse"));
                return "created";
            } catch (ConflictException exception) {
                return "conflict";
            }
        };

        try (ExecutorService executor = Executors.newFixedThreadPool(ATTEMPTS)) {
            List<Future<String>> results = executor.invokeAll(Collections.nCopies(ATTEMPTS, signUp));

            assertThat(results).extracting(Future::get).containsOnlyOnce("created");
            assertThat(results).extracting(Future::get).filteredOn("conflict"::equals).hasSize(ATTEMPTS - 1);
        }
        assertThat(jdbcTemplate.queryForObject("select count(*) from users where email = 'race@example.com'", Integer.class))
                .isEqualTo(1);
    }
}
