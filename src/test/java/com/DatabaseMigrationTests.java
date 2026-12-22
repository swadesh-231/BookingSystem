package com;

import org.junit.jupiter.api.Test;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.jdbc.core.JdbcTemplate;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import static org.assertj.core.api.Assertions.assertThat;

@Testcontainers
class DatabaseMigrationTests {

    @Container
    private static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:17-alpine");

    @Test
    void createsSchemaOnEmptyDatabaseAndKeepsDataAcrossRestarts() {
        try (var firstRun = startApplication()) {
            jdbc(firstRun).update("insert into users (name, email, password) values ('Asha', 'asha@example.com', 'hash')");
        }

        try (var secondRun = startApplication()) {
            assertThat(jdbc(secondRun).queryForList("select email from users", String.class))
                    .containsExactly("asha@example.com");
        }
    }

    private ConfigurableApplicationContext startApplication() {
        return new SpringApplicationBuilder(BookingSystemApplication.class)
                .web(WebApplicationType.NONE)
                .run("--spring.datasource.url=" + POSTGRES.getJdbcUrl(),
                        "--spring.datasource.username=" + POSTGRES.getUsername(),
                        "--spring.datasource.password=" + POSTGRES.getPassword());
    }

    private JdbcTemplate jdbc(ConfigurableApplicationContext context) {
        return context.getBean(JdbcTemplate.class);
    }
}
