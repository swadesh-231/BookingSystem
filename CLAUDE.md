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

Tests start their own PostgreSQL through Testcontainers, so Docker must be running; they need no environment variables. `bootRun` needs a reachable PostgreSQL. Gradle doesn't track environment variables, so use `--rerun` when only those changed.

## Architecture

A Spring Boot 4.2.1 / Java 21 service, a hotel booking backend. The entities, configuration, migrations, response envelope and authentication (`/auth/**`) exist; the other features are not built yet. The stack is Spring MVC, Spring Data JPA on PostgreSQL, Flyway, Spring Security with OAuth2 client, Bean Validation, MapStruct, Stripe, Actuator and Lombok. Specifications, the feature order and current status are in `docs/`; start with `docs/PROGRESS.md`.

- The root package is `com` itself (main class `com.BookingSystemApplication`), so new code goes in `com.*` subpackages to be picked up by component and entity scanning.
- Spring Boot 4 splits starters and auto-configuration into modules (`starter-webmvc`, a matching `-test` starter for each, packages such as `org.springframework.boot.jdbc.autoconfigure`). Examples and imports written for Boot 3.x may not apply.
- `GlobalResponseHandler` wraps every body returned from `com.controller` in `ApiResponse`, so controllers return plain records, never `String`. For errors, throw `ResourceNotFoundException` (404), `ConflictException` (409) or Spring Security's `AccessDeniedException` (403); `GlobalExceptionHandler` maps them.
- `SecurityConfig` denies every path it doesn't list, so a new top-level path must be added there. The principal is `AuthenticatedUser`; the user and roles are reloaded on each request.
- `src/test/resources/postman` holds the API workflow; run it against a running app with `postman collection run`.

## Configuration

`src/main/resources/application.yaml` expects the environment variables `DB_URL`, `JWT_ACCESS_SECRET`, `JWT_REFRESH_SECRET`, `JWT_ACCESS_TOKEN_EXP_MS`, `JWT_REFRESH_TOKEN_EXP_MS`, `STRIPE_SECRET_KEY` and `STRIPE_WEBHOOK_SECRET`; `FRONTEND_URL` and `REFRESH_COOKIE_SECURE` are optional. `main` loads `.env` from the working directory through `com.config.EnvConfig`; real environment variables take precedence. Tests don't run `main`; `src/test/resources/config/application.yaml` overrides these values with dummies. `JwtProperties` refuses to start with secrets under 32 bytes or two equal secrets.

Flyway owns the schema (`src/main/resources/db/migration`) and Hibernate only validates it, so every entity change needs a new migration. Flyway refuses a non-empty database that has no history table.

Inject `java.time.Clock` (zone from `app.time-zone`) instead of calling `now()` without it.

The context path is `/api/v1`, so Actuator is served under `/api/v1/actuator`.
