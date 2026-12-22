package com.dto.validation;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class TextConstraintTests {

    private final Validator validator = Validation.buildDefaultValidatorFactory().getValidator();

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", "Sea View", "two\nlines", "मुंबई", "🏨"})
    void acceptsStorableText(String text) {
        assertThat(validator.validate(new Storable(text, List.of("ok")))).isEmpty();
    }

    @Test
    void rejectsNullCharactersInFieldsAndListElements() {
        assertThat(validator.validate(new Storable("a\0b", List.of("ok", "a\0b"))))
                .extracting(violation -> violation.getPropertyPath() + ": " + violation.getMessage())
                .containsExactlyInAnyOrder(
                        "text: must not contain null characters",
                        "items[1].<list element>: must not contain null characters");
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"Asha", " Asha ", "\nAsha\n"})
    void acceptsMissingOrFilledOptionalText(String text) {
        assertThat(validator.validate(new Optional(text))).isEmpty();
    }

    @ParameterizedTest
    @ValueSource(strings = {"", " ", "\n\t"})
    void rejectsBlankOptionalText(String text) {
        assertThat(validator.validate(new Optional(text)))
                .extracting("message").containsExactly("must not be blank");
    }

    record Storable(@NoNullCharacters String text, List<@NoNullCharacters String> items) {
    }

    record Optional(@NullOrNotBlank String text) {
    }
}
