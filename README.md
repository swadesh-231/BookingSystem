# BookingSystem

A booking system backend built with Spring Boot. The project is currently a scaffold: it has no endpoints or entities yet.

## Stack

Java 21, Spring Boot 4.2.1, Spring MVC, Spring Data JPA, Spring Security with OAuth2 client, PostgreSQL, Gradle.

## Requirements

- JDK 21
- A reachable PostgreSQL database

## Configuration

Set these as environment variables, or put them in a `.env` file in the project root:

| Variable | Purpose |
| --- | --- |
| `DB_URL` | JDBC URL of the PostgreSQL database |
| `JWT_ACCESS_SECRET` | Secret for access tokens |
| `JWT_REFRESH_SECRET` | Secret for refresh tokens |
| `JWT_ACCESS_TOKEN_EXP_MS` | Access token lifetime in milliseconds |
| `JWT_REFRESH_TOKEN_EXP_MS` | Refresh token lifetime in milliseconds |

Only `bootRun` reads `.env`. For `build` and `test`, export the variables.

> **Warning:** Hibernate runs with `ddl-auto: create-drop`, so running the app or the tests drops and recreates the mapped tables.

## Run

```sh
./gradlew bootRun
./gradlew build
./gradlew test
```

The app is served under `/api/v1`.
