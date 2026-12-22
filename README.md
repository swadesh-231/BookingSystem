# BookingSystem

A hotel booking backend built with Spring Boot. The data model and database schema are in place; there are no endpoints yet. See [docs/PROJECT_OVERVIEW.md](docs/PROJECT_OVERVIEW.md) for the specification and [docs/PROGRESS.md](docs/PROGRESS.md) for status.

## Stack

Java 21, Spring Boot 4.2.1, Spring MVC, Spring Data JPA, Spring Security with OAuth2 client, PostgreSQL, Flyway, Stripe, Gradle.

## Requirements

- JDK 21
- A reachable PostgreSQL database, empty on first run
- Docker, for the tests

## Configuration

Set these as environment variables, or put them in a `.env` file in the project root:

| Variable | Purpose |
| --- | --- |
| `DB_URL` | JDBC URL of the PostgreSQL database |
| `JWT_ACCESS_SECRET` | Secret for access tokens |
| `JWT_REFRESH_SECRET` | Secret for refresh tokens |
| `JWT_ACCESS_TOKEN_EXP_MS` | Access token lifetime in milliseconds |
| `JWT_REFRESH_TOKEN_EXP_MS` | Refresh token lifetime in milliseconds |
| `STRIPE_SECRET_KEY` | Stripe API key |
| `STRIPE_WEBHOOK_SECRET` | Stripe webhook signing secret |
| `FRONTEND_URL` | Optional; defaults to `http://localhost:3000` |

The tests use dummy values and their own database, so they need none of these and never read `.env`.

Flyway creates and updates the schema at startup. It refuses a database that already has tables but no Flyway history, such as one left over from before Flyway was added; use an empty database in that case.

## Run

```sh
./gradlew bootRun
./gradlew build
./gradlew test
```

The app is served under `/api/v1`.
