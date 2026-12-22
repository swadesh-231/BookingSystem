package com.config;

import com.AcceptanceTest;
import jakarta.validation.Validator;
import jakarta.validation.constraints.Past;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

class ValidationConfigTests extends AcceptanceTest {

    @Autowired
    private Validator validator;

    @Test
    void comparesDatesWithTheApplicationClock() {
        clock.setDate(LocalDate.of(2001, 1, 1));

        assertThat(validator.validate(new Dated(LocalDate.of(2000, 12, 31)))).isEmpty();
        assertThat(validator.validate(new Dated(LocalDate.of(2001, 1, 1)))).hasSize(1);
    }

    record Dated(@Past LocalDate date) {
    }
}
