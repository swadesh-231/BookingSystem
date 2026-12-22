package com.exception;

import com.config.ClockConfig;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(GlobalExceptionHandlerTests.FailingController.class)
@Import({ClockConfig.class, GlobalExceptionHandlerTests.FailingController.class})
@ExtendWith(OutputCaptureExtension.class)
@WithMockUser
class GlobalExceptionHandlerTests {

    @Autowired
    private MockMvc mockMvc;

    @ParameterizedTest
    @CsvSource({
            "/fail/missing, 404, NOT_FOUND, Hotel 7 not found",
            "/fail/conflict, 409, CONFLICT, Email already registered",
            "/fail/denied, 403, FORBIDDEN, Not your hotel"
    })
    void mapsKnownExceptions(String path, int code, String name, String message) throws Exception {
        mockMvc.perform(get(path))
                .andExpect(status().is(code))
                .andExpect(jsonPath("$.data").value(nullValue()))
                .andExpect(jsonPath("$.error.status").value(name))
                .andExpect(jsonPath("$.error.message").value(message))
                .andExpect(jsonPath("$.error.subErrors").value(empty()))
                .andExpect(jsonPath("$.timeStamp").isNotEmpty());
    }

    @Test
    void listsEveryInvalidBodyField() throws Exception {
        mockMvc.perform(post("/fail/body").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"city\": \" \", \"rooms\": 0}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.status").value("BAD_REQUEST"))
                .andExpect(jsonPath("$.error.message").value("Validation failed"))
                .andExpect(jsonPath("$.error.subErrors").value(contains(
                        "city: must not be blank",
                        "rooms: must be greater than or equal to 1")));
    }

    @Test
    void listsInvalidQueryParameter() throws Exception {
        mockMvc.perform(get("/fail/parameter").param("rooms", "0"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.message").value("Validation failed"))
                .andExpect(jsonPath("$.error.subErrors").value(contains(
                        "rooms: must be greater than or equal to 1")));
    }

    @Test
    void rejectsMalformedJsonWithoutParserDetails() throws Exception {
        mockMvc.perform(post("/fail/body").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"city\": "))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.status").value("BAD_REQUEST"))
                .andExpect(jsonPath("$.error.message").isNotEmpty())
                .andExpect(content().string(not(containsString("jackson"))));
    }

    @Test
    void rejectsMissingParameter() throws Exception {
        mockMvc.perform(get("/fail/parameter"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.message").value(containsString("rooms")));
    }

    @Test
    void rejectsPathVariableOfWrongType() throws Exception {
        mockMvc.perform(get("/fail/id/abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.status").value("BAD_REQUEST"))
                .andExpect(jsonPath("$.error.message").value(containsString("id")));
    }

    @Test
    void rejectsUnsupportedContentType() throws Exception {
        mockMvc.perform(post("/fail/body").with(csrf()).contentType(MediaType.TEXT_PLAIN).content("city"))
                .andExpect(status().isUnsupportedMediaType())
                .andExpect(jsonPath("$.error.status").value("UNSUPPORTED_MEDIA_TYPE"));
    }

    @Test
    void rejectsUnsupportedMethod() throws Exception {
        mockMvc.perform(post("/fail/missing").with(csrf()))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(jsonPath("$.error.status").value("METHOD_NOT_ALLOWED"));
    }

    @Test
    void namesInvalidElementOfListBody() throws Exception {
        mockMvc.perform(post("/fail/ids").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("[1, -2]"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.message").value("Validation failed"))
                .andExpect(jsonPath("$.error.subErrors").value(contains("guestIds: must be greater than 0")));
    }

    @Test
    void answersInJsonWhenClientAsksForAnotherFormat() throws Exception {
        mockMvc.perform(get("/fail/missing").accept(MediaType.TEXT_HTML))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.error.status").value("NOT_FOUND"));
    }

    @Test
    void hidesAndLogsUnexpectedErrors(CapturedOutput output) throws Exception {
        mockMvc.perform(get("/fail/unexpected"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.error.status").value("INTERNAL_SERVER_ERROR"))
                .andExpect(jsonPath("$.error.message").value("Something went wrong"))
                .andExpect(content().string(not(containsString("jdbc"))));

        assertThat(output).contains("connection to jdbc lost");
    }

    record SampleRequest(@NotBlank String city, @Min(1) int rooms) {
    }

    @RestController
    static class FailingController {

        @GetMapping("/fail/missing")
        void missing() {
            throw new ResourceNotFoundException("Hotel 7 not found");
        }

        @GetMapping("/fail/conflict")
        void conflict() {
            throw new ConflictException("Email already registered");
        }

        @GetMapping("/fail/denied")
        void denied() {
            throw new AccessDeniedException("Not your hotel");
        }

        @GetMapping("/fail/unexpected")
        void unexpected() {
            throw new IllegalStateException("connection to jdbc lost");
        }

        @PostMapping("/fail/body")
        void body(@Valid @RequestBody SampleRequest request) {
        }

        @PostMapping("/fail/ids")
        void ids(@RequestBody List<@Positive Long> guestIds) {
        }

        @GetMapping("/fail/parameter")
        void parameter(@RequestParam @Min(1) int rooms) {
        }

        @GetMapping("/fail/id/{id}")
        void id(@PathVariable Long id) {
        }
    }
}
