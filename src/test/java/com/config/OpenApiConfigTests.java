package com.config;

import com.AcceptanceTest;
import com.jayway.jsonpath.DocumentContext;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.annotation.AnnotatedElementUtils;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class OpenApiConfigTests extends AcceptanceTest {

    @Autowired
    @Qualifier("requestMappingHandlerMapping")
    private RequestMappingHandlerMapping handlerMapping;

    @Test
    void describesEveryEndpoint() throws Exception {
        Set<String> implemented = handlerMapping.getHandlerMethods().entrySet().stream()
                .filter(entry -> entry.getValue().getBeanType().getPackageName().equals("com.controller"))
                .filter(entry -> AnnotatedElementUtils.hasAnnotation(entry.getValue().getBeanType(), ResponseBody.class))
                .flatMap(entry -> entry.getKey().getMethodsCondition().getMethods().stream()
                        .map(method -> method.name().toLowerCase() + " " + entry.getKey().getPatternValues().iterator().next()))
                .collect(Collectors.toSet());
        Map<String, Map<String, Object>> paths = document().read("$.paths");
        Set<String> described = paths.entrySet().stream()
                .flatMap(path -> path.getValue().keySet().stream().map(method -> method + " " + path.getKey()))
                .collect(Collectors.toSet());

        assertThat(implemented).hasSize(33);
        assertThat(described).isEqualTo(implemented);
    }

    @ParameterizedTest
    @CsvSource({
            "/bookings/init, post, 200, #/components/schemas/BookingResponse",
            "/auth/signup, post, 201, #/components/schemas/UserResponse"
    })
    void showsTheEnvelopeAroundResponses(String path, String method, String code, String schema) throws Exception {
        Map<String, Object> envelope = document().read(
                "$.paths['%s'].%s.responses['%s'].content['application/json'].schema.properties".formatted(path, method, code));

        assertThat(envelope).containsOnlyKeys("timeStamp", "data", "error");
        assertThat(envelope.get("data")).isEqualTo(Map.of("$ref", schema));
        assertThat(envelope.get("error")).isEqualTo(Map.of("type", "null"));
    }

    @Test
    void describesErrorsAndEmptyResponses() throws Exception {
        DocumentContext document = document();

        assertThat(document.<String>read("$.paths['/bookings/init'].post.responses.default.content['application/json'].schema['$ref']"))
                .isEqualTo("#/components/schemas/ErrorResponse");
        assertThat(document.<Map<String, Object>>read("$.components.schemas.ErrorResponse.properties.error.properties"))
                .containsOnlyKeys("status", "message", "subErrors");
        assertThat(document.<Map<String, Object>>read("$.paths['/bookings/{bookingId}/cancel'].post.responses['204']"))
                .doesNotContainKey("content");
    }

    @Test
    void describesPurposeAndRealSuccessCodeOfEveryEndpoint() throws Exception {
        Map<String, Map<String, Map<String, Object>>> paths = document().read("$.paths");
        Map<String, List<String>> byCode = new TreeMap<>();

        paths.forEach((path, operations) -> operations.forEach((method, operation) -> {
            assertThat(operation).as(method + " " + path).containsKeys("summary", "tags");
            ((Map<?, ?>) operation.get("responses")).keySet().stream()
                    .filter(code -> !code.equals("default"))
                    .forEach(code -> byCode.computeIfAbsent(code.toString(), key -> new ArrayList<>())
                            .add(method + " " + path));
        }));

        assertThat(byCode).containsOnlyKeys("200", "201", "204");
        assertThat(byCode.get("200")).hasSize(20);
        assertThat(byCode.get("201")).containsExactlyInAnyOrder("post /auth/signup", "post /users/guests",
                "post /admin/hotels", "post /admin/hotels/{hotelId}/rooms");
        assertThat(byCode.get("204")).hasSize(9);
    }

    @Test
    void marksProtectedEndpointsOnly() throws Exception {
        DocumentContext document = document();

        assertThat(document.<String>read("$.components.securitySchemes.bearerAuth.scheme")).isEqualTo("bearer");
        for (String path : List.of("['/bookings/init'].post", "['/users/profile'].get", "['/admin/hotels'].post")) {
            assertThat(document.<List<Map<String, Object>>>read("$.paths" + path + ".security"))
                    .as(path).containsExactly(Map.of("bearerAuth", List.of()));
        }
        for (String path : List.of("['/auth/login'].post", "['/hotels/search'].get", "['/webhook/payment'].post")) {
            assertThat(document.<Map<String, Object>>read("$.paths" + path)).as(path).doesNotContainKey("security");
        }
    }

    @Test
    void hidesTheAuthenticatedUserAndListsQueryParameters() throws Exception {
        DocumentContext document = document();

        assertThat(document.<Map<String, Object>>read("$.paths['/users/profile'].get")).doesNotContainKey("parameters");
        assertThat(document.<List<String>>read("$.paths['/hotels/search'].get.parameters[*].name"))
                .containsExactlyInAnyOrder("city", "checkInDate", "checkOutDate", "roomsCount", "page", "size");
    }

    @ParameterizedTest
    @ValueSource(strings = {"/swagger-ui/index.html", "/v3/api-docs/swagger-config"})
    void servesTheUserInterface(String path) throws Exception {
        mockMvc.perform(get(path)).andExpect(status().isOk());
    }

    private DocumentContext document() throws Exception {
        return JsonPath.parse(mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString());
    }
}
