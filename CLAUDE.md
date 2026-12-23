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

A Spring Boot 4.2.1 / Java 21 service, a hotel booking backend. All features except OAuth2 login (F15) are built. The stack is Spring MVC, Spring Data JPA on PostgreSQL, Flyway, Spring Security with OAuth2 client, Bean Validation, MapStruct, Stripe, springdoc, Actuator and Lombok. Specifications, the feature order and current status are in `docs/`, which is git-ignored and exists only locally; start with `docs/PROGRESS.md`.

- `.claude/agents/standards.md` is the engineering standard for this project; read it before writing code.
- The root package is `com` itself (main class `com.BookingSystemApplication`), so new code goes in `com.*` subpackages to be picked up by component and entity scanning.
- Spring Boot 4 splits starters and auto-configuration into modules (`starter-webmvc`, a matching `-test` starter for each, packages such as `org.springframework.boot.jdbc.autoconfigure`). Examples and imports written for Boot 3.x may not apply.
- `GlobalResponseHandler` wraps every body returned from `com.controller` in `ApiResponse`, so controllers return `ResponseEntity` with a record, never a `String` or an envelope. For errors, throw `ResourceNotFoundException` (404), `ConflictException` (409) or Spring Security's `AccessDeniedException` (403); `GlobalExceptionHandler` maps them.
- There is no frontend. The one HTML page is the Thymeleaf template `payment-status`, served by `PaymentPageController`, which returns a view name instead of a `ResponseEntity`.
- `SecurityConfig` denies every path it doesn't list, so a new top-level path must be added there. `JwtAuthFilter` checks access tokens and reloads the user and roles on each request. It is created in `SecurityConfig` and is not a bean, because `@WebMvcTest` would otherwise load it. Controllers get the caller's ID from `CurrentUser`.
- Every endpoint under `/admin`, `/users` and `/bookings` has `@PreAuthorize("hasAuthority('…')")` with one `Permission`. `Role` lists the permissions of each role; `PermissionAcceptanceTests` fails if an endpoint or a permission is left out.
- Never save an `Inventory` entity: it would overwrite concurrent reservations. Use the column updates in `InventoryRepository`, which lock rows in room and date order.
- Lock the booking (`findAndLockById`) before changing it or its payments, and make that the first load of the row in the transaction.
- Never call Stripe inside a transaction. `PaymentRecords` holds the transactions, `PaymentServiceImpl` and `Refunds` make the calls between them.
- Request records use `@NoNullCharacters` on every free text and `@StorableDate` on every date, because PostgreSQL rejects what those exclude.
- Acceptance tests extend `AcceptanceTest`, `BookingFixture` or `PaymentFixture`. They commit, so don't add `@Transactional`; `clock` sets the time and `paymentGateway` is a mock.
- `src/test/resources/postman` holds the API workflow; run it against a running app with `postman collection run`.

## Configuration

`src/main/resources/application.yaml` expects the environment variables `DB_URL`, `JWT_ACCESS_SECRET`, `JWT_REFRESH_SECRET`, `JWT_ACCESS_TOKEN_EXP_MS`, `JWT_REFRESH_TOKEN_EXP_MS`, `STRIPE_SECRET_KEY` and `STRIPE_WEBHOOK_SECRET`; `HOTEL_MANAGER_EMAIL` with `HOTEL_MANAGER_PASSWORD` (creates a manager account), `APP_BASE_URL` (public address Stripe returns guests to), `FRONTEND_URL` (CORS only), `REFRESH_COOKIE_SECURE` and `STRIPE_API_BASE` (only for tests against a stand-in) are optional. `main` loads `.env` from the working directory, then from `/etc/secrets` (Render secret files), through `com.config.EnvConfig`; real environment variables take precedence. Tests don't run `main`; `src/test/resources/config/application.yaml` overrides these values with dummies. `JwtProperties` refuses to start with secrets under 32 bytes or two equal secrets.

Flyway owns the schema (`src/main/resources/db/migration`) and Hibernate only validates it, so every entity change needs a new migration. Flyway refuses a non-empty database that has no history table.

`app.scheduling.enabled` turns the scheduled jobs off; tests do this and call the jobs directly.

Inject `java.time.Clock` (zone from `app.time-zone`) instead of calling `now()` without it.

The context path is `/api/v1`, so Actuator is served under `/api/v1/actuator`. `RootRedirectConfig` sends `/` to the Swagger UI with a Tomcat valve, because `/` is outside the context.
