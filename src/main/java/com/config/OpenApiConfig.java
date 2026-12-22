package com.config;

import com.security.AuthenticatedUser;
import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.Operation;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.media.ArraySchema;
import io.swagger.v3.oas.models.media.Content;
import io.swagger.v3.oas.models.media.DateTimeSchema;
import io.swagger.v3.oas.models.media.MediaType;
import io.swagger.v3.oas.models.media.ObjectSchema;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.oas.models.media.StringSchema;
import io.swagger.v3.oas.models.responses.ApiResponse;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springdoc.core.utils.SpringDocUtils;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;
import java.util.Set;

@Configuration
public class OpenApiConfig {

    private static final String BEARER = "bearerAuth";
    private static final String ERROR_SCHEMA = "ErrorResponse";
    private static final String JSON = org.springframework.http.MediaType.APPLICATION_JSON_VALUE;
    private static final List<String> PROTECTED_PATHS = List.of("/admin/", "/users/", "/bookings/");

    static {
        SpringDocUtils.getConfig().addRequestWrapperToIgnore(AuthenticatedUser.class);
    }

    @Bean
    OpenAPI bookingSystemApi() {
        return new OpenAPI()
                .info(new Info().title("BookingSystem").version("v1"))
                .components(new Components()
                        .addSecuritySchemes(BEARER, new SecurityScheme()
                                .type(SecurityScheme.Type.HTTP).scheme("bearer").bearerFormat("JWT")));
    }

    @Bean
    OpenApiCustomizer responseContract() {
        return api -> {
            api.getComponents().addSchemas(ERROR_SCHEMA, envelope(nullSchema(), errorSchema()));
            api.getPaths().forEach((path, item) ->
                    item.readOperations().forEach(operation -> describeContract(path, operation)));
        };
    }

    private void describeContract(String path, Operation operation) {
        operation.getResponses().values().forEach(this::wrapInEnvelope);
        operation.getResponses().setDefault(errorResponse());
        requireLogin(path, operation);
    }

    private void wrapInEnvelope(ApiResponse response) {
        if (response.getContent() != null) {
            response.getContent().values().forEach(
                    body -> body.setSchema(envelope(body.getSchema(), nullSchema())));
        }
    }

    private void requireLogin(String path, Operation operation) {
        if (PROTECTED_PATHS.stream().anyMatch(path::startsWith)) {
            operation.addSecurityItem(new SecurityRequirement().addList(BEARER));
        }
    }

    private ApiResponse errorResponse() {
        return new ApiResponse().description("Error").content(new Content().addMediaType(JSON,
                new MediaType().schema(new Schema<>().$ref(ERROR_SCHEMA))));
    }

    private Schema<?> envelope(Schema<?> data, Schema<?> error) {
        return new ObjectSchema()
                .addProperty("timeStamp", new DateTimeSchema())
                .addProperty("data", data)
                .addProperty("error", error);
    }

    private Schema<?> nullSchema() {
        return new Schema<>().types(Set.of("null"));
    }

    private Schema<?> errorSchema() {
        return new ObjectSchema()
                .addProperty("status", new StringSchema())
                .addProperty("message", new StringSchema())
                .addProperty("subErrors", new ArraySchema().items(new StringSchema()));
    }
}
