package com.config;

import com.AcceptanceTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class RootRedirectConfigTests extends AcceptanceTest {

    @LocalServerPort
    private int port;

    @ParameterizedTest
    @ValueSource(strings = {"GET", "HEAD"})
    void sendsVisitorsOfTheRootToTheApiDocs(String method) throws Exception {
        HttpResponse<String> response = call(method, "/");

        assertThat(response.statusCode()).isEqualTo(302);
        assertThat(response.headers().firstValue("Location")).contains("/api/v1/swagger-ui.html");
    }

    @Test
    void leavesEveryOtherPathAlone() throws Exception {
        assertThat(call("GET", "/elsewhere").statusCode()).isEqualTo(404);
        assertThat(call("GET", "/api/v1/actuator/health").statusCode()).isEqualTo(200);
    }

    private HttpResponse<String> call(String method, String path) throws IOException, InterruptedException {
        HttpRequest request = HttpRequest.newBuilder(URI.create("http://localhost:" + port + path))
                .method(method, HttpRequest.BodyPublishers.noBody())
                .build();
        try (HttpClient client = HttpClient.newHttpClient()) {
            return client.send(request, HttpResponse.BodyHandlers.ofString());
        }
    }
}
