# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Commands

```sh
./gradlew assemble      # compile and package, no tests
./gradlew build         # assemble + tests
./gradlew test          # all tests (JUnit 5)
./gradlew test --tests 'com.BookingSystemApplicationTests.contextLoads'   # single test
./gradlew bootRun       # run the app
```

No linter or formatter is configured. `bootRun` can report `BUILD SUCCESSFUL` even when the application failed to start, so check its log output.

`@SpringBootTest` tests and `bootRun` start the full application, so they need a reachable PostgreSQL. There is no test profile or embedded database.

## Architecture

A Spring Boot 4.2.1 / Java 21 service, currently only a scaffold: the application class and a `contextLoads` test. There are no controllers, entities, repositories or security configuration yet. The intended stack, from `build.gradle`, is Spring MVC, Spring Data JPA on PostgreSQL, Spring Security with OAuth2 client, Bean Validation, Actuator and Lombok.

- The root package is `com` itself (main class `com.BookingSystemApplication`), so new code goes in `com.*` subpackages to be picked up by component and entity scanning.
- Spring Boot 4 splits starters and auto-configuration into modules (`starter-webmvc`, a matching `-test` starter for each, packages such as `org.springframework.boot.jdbc.autoconfigure`). Examples and imports written for Boot 3.x may not apply.

## Configuration

`src/main/resources/application.yaml` expects the environment variables `DB_URL`, `JWT_ACCESS_SECRET`, `JWT_REFRESH_SECRET`, `JWT_ACCESS_TOKEN_EXP_MS` and `JWT_REFRESH_TOKEN_EXP_MS`. `main` loads `.env` from the working directory through `com.config.EnvConfig`; real environment variables take precedence. Tests don't run `main`, so export the variables or set them in the IDE run configuration for `test` and `build`. No code reads the `security.jwt.*` properties yet.

Hibernate `ddl-auto` is set to `create-drop`: running the app or tests drops and recreates the mapped tables in the target database.

The context path is `/api/v1`, so Actuator is served under `/api/v1/actuator`.
