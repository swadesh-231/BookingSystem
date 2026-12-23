# BookingSystem

A hotel booking backend. Managers publish hotels, rooms and daily inventory with demand-based prices. Guests search, book, pay through Stripe Checkout and can cancel for a refund.

Built with Java 21, Spring Boot, PostgreSQL, Flyway, Stripe and Gradle.

## Requirements

- JDK 21
- PostgreSQL, with an empty database on first run
- Docker, for tests

## Configuration

Set these as environment variables or in a `.env` file in the project root.

| Variable | Value |
| --- | --- |
| `DB_URL` | `jdbc:postgresql://host:5432/database?user=name&password=secret` |
| `JWT_ACCESS_SECRET` | At least 32 bytes |
| `JWT_REFRESH_SECRET` | At least 32 bytes, different from the access secret |
| `JWT_ACCESS_TOKEN_EXP_MS` | Access token lifetime in milliseconds |
| `JWT_REFRESH_TOKEN_EXP_MS` | Refresh token lifetime in milliseconds |
| `STRIPE_SECRET_KEY` | Stripe API key |
| `STRIPE_WEBHOOK_SECRET` | Stripe webhook signing secret |

Optional:

| Variable | Value |
| --- | --- |
| `HOTEL_MANAGER_EMAIL`, `HOTEL_MANAGER_PASSWORD` | Creates a manager account at startup. Password needs at least 8 characters |
| `APP_BASE_URL` | Public address of the app, default `http://localhost:8080` |
| `FRONTEND_URL` | Allowed CORS origin, default `http://localhost:3000` |
| `PORT` | Default `8080` |
| `REFRESH_COOKIE_SECURE` | Default `true` |

## Run

```sh
./gradlew bootRun
./gradlew test
./gradlew build
```

- API: `http://localhost:8080/api/v1`
- Swagger UI: `http://localhost:8080/api/v1/swagger-ui.html`

## Stripe webhook

Point it at `/api/v1/webhook/payment` with these events:

- `checkout.session.completed`
- `checkout.session.async_payment_succeeded`
- `checkout.session.async_payment_failed`
- `checkout.session.expired`
- `refund.failed`

## Deploy

Deploy with the `Dockerfile`. Use `/api/v1/actuator/health` as the health check and set `SERVER_FORWARD_HEADERS_STRATEGY=framework`.
