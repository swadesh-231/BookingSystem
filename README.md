# BookingSystem

A hotel booking backend built with Spring Boot. Hotel managers publish hotels, rooms and daily inventory with demand-based prices. Guests search, reserve, pay through Stripe Checkout and can cancel for a full refund.

## Stack

Java 21, Spring Boot 4.2.1, Spring MVC, Spring Data JPA, Spring Security with OAuth2 client, PostgreSQL, Flyway, MapStruct, Stripe, springdoc, Gradle.

## Requirements

- JDK 21
- A reachable PostgreSQL database, empty on first run
- Docker, for the tests

## Configuration

Set these as environment variables, or put them in a `.env` file in the project root:

| Variable | Purpose |
| --- | --- |
| `DB_URL` | JDBC URL of the PostgreSQL database |
| `JWT_ACCESS_SECRET` | Secret for access tokens, at least 32 bytes |
| `JWT_REFRESH_SECRET` | Secret for refresh tokens, at least 32 bytes and different from the access secret |
| `JWT_ACCESS_TOKEN_EXP_MS` | Access token lifetime in milliseconds |
| `JWT_REFRESH_TOKEN_EXP_MS` | Refresh token lifetime in milliseconds |
| `STRIPE_SECRET_KEY` | Stripe API key. Use a restricted key that can write Checkout Sessions and Refunds |
| `STRIPE_WEBHOOK_SECRET` | Stripe webhook signing secret |
| `HOTEL_MANAGER_EMAIL`, `HOTEL_MANAGER_PASSWORD` | Optional, but only together. The only way to add a hotel manager. Creates one at startup if the email is not registered yet. The password needs at least 8 characters |
| `APP_BASE_URL` | Optional; the public address of this service without `/api/v1`. Stripe sends guests back to it after checkout. Defaults to `RENDER_EXTERNAL_URL` on Render, otherwise `http://localhost:8080` |
| `PORT` | Optional; defaults to `8080` |
| `FRONTEND_URL` | Optional; the only origin allowed by CORS, defaults to `http://localhost:3000` |
| `REFRESH_COOKIE_SECURE` | Optional; defaults to `true`. Set to `false` if a client won't send secure cookies over local HTTP |

The tests use dummy values and their own database, so they need none of these and never read `.env`.

Flyway creates and updates the schema at startup. It refuses a database that already has tables but no Flyway history, such as one left over from before Flyway was added; use an empty database in that case.

## Deploy

The `Dockerfile` builds the app without running the tests; run `./gradlew build` first. On Render, create a Docker web service with the health check path `/api/v1/actuator/health`, set `SERVER_FORWARD_HEADERS_STRATEGY=framework`, and set `DB_URL` in the form `jdbc:postgresql://host:5432/database?user=name&password=secret`. For the other variables, either set them one by one or upload your `.env` as a secret file named `.env`; the app reads it from `/etc/secrets`, and variables set on the service win over the file.

## Run

```sh
./gradlew bootRun
./gradlew build
./gradlew test
```

The app is served under `/api/v1`, with the Swagger UI at `/api/v1/swagger-ui.html`; the root address `/` redirects there.

After checkout, Stripe sends the guest to `/api/v1/payments/{reference}/status`, a page served by this app that shows the booking and the state of the payment. It needs no login, because the reference is random and known only to the guest and Stripe.

Payments are confirmed only by Stripe's webhook. Point a Stripe webhook endpoint at `/api/v1/webhook/payment` for these events:

- `checkout.session.completed`
- `checkout.session.async_payment_succeeded`
- `checkout.session.async_payment_failed`
- `checkout.session.expired`
- `refund.failed`
