package com;

import com.config.MutableClock;
import com.config.MutableClockConfig;
import com.config.PostgresTestConfig;
import com.entity.enums.Role;
import com.security.JwtService;
import org.junit.jupiter.api.AfterEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;

@SpringBootTest
@AutoConfigureMockMvc
@Import({PostgresTestConfig.class, MutableClockConfig.class})
public abstract class AcceptanceTest {

    @Autowired
    protected MockMvc mockMvc;

    @Autowired
    protected MutableClock clock;

    @Autowired
    protected JdbcTemplate jdbc;

    @Autowired
    private JwtService jwtService;

    @AfterEach
    void resetSharedState() {
        jdbc.execute("truncate table users cascade");
        clock.reset();
    }

    protected Long createUser(String name, Role... roles) {
        Long id = jdbc.queryForObject("""
                insert into users (name, email, password) values (?, lower(?) || '@example.com', 'hash') returning id""",
                Long.class, name, name);
        jdbc.update("insert into user_roles (user_id, role) values (?, 'GUEST')", id);
        for (Role role : roles) {
            jdbc.update("insert into user_roles (user_id, role) values (?, ?) on conflict do nothing", id, role.name());
        }
        return id;
    }

    protected ResultActions callAs(Long userId, HttpMethod method, String path) throws Exception {
        return callAs(userId, method, path, null);
    }

    protected ResultActions callAs(Long userId, HttpMethod method, String path, String body) throws Exception {
        var builder = request(method, path)
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + jwtService.createAccessToken(userId));
        if (body != null) {
            builder.contentType(MediaType.APPLICATION_JSON).content(body);
        }
        return mockMvc.perform(builder);
    }
}
