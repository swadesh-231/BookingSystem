package com.repository;

import com.config.PostgresTestConfig;
import com.entity.User;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;

import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

@DataJpaTest
@Import(PostgresTestConfig.class)
class UserRepositoryTests {

    @Autowired
    private UserRepository userRepository;

    @Test
    void refusesEmailsThatDifferOnlyInCase() {
        userRepository.saveAndFlush(user("a@x.com"));

        assertThatExceptionOfType(DataIntegrityViolationException.class)
                .isThrownBy(() -> userRepository.saveAndFlush(user("A@x.com")));
    }

    private User user(String email) {
        return User.builder().name("Asha").email(email).password("hash").build();
    }
}
