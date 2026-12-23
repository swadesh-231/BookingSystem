# Frontend prompt

Before you use this: set up React + TypeScript with Bun, run it on port 3000 (`server: { port: 3000, strictPort: true }` in Vite) and start the backend. The backend accepts requests only from `FRONTEND_URL`, which is `http://localhost:3000` by default.

---

Build the frontend for my hotel booking app. The React + TypeScript + Bun project is already set up; keep my setup. Use Bun for everything. Ask before adding a library beyond React Router, TanStack Query, React Hook Form, Zod, Tailwind CSS and openapi-typescript.

## Backend

- Base URL `http://localhost:8080/api/v1`, in one env variable.
- Generate types from `http://localhost:8080/api/v1/v3/api-docs`. Never guess an endpoint or field.
- Every JSON answer is `{ timeStamp, data, error }`. Unwrap `data` in one API client.
- Errors are `{ status, message, subErrors: ["field: message"] }`. Show `subErrors` next to their fields.
- 204 has no body. 409 means a conflict (sold out, expired, wrong state): show `message`.

## Login

- `POST /auth/login` returns `{ accessToken }` and sets an HttpOnly refresh cookie.
- Keep the access token in memory only, never in localStorage. Send it as a Bearer token.
- Send auth calls with `credentials: "include"`. On a 401, call `POST /auth/refresh` once, share that call between parallel requests, retry, then go to login. Also refresh on page load.
- There is no logout endpoint yet. Clear the token and all cached data, and remember "logged out" so that a reload does not sign the user back in.

## Roles (RBAC)

| Who | Role | Can open |
| --- | --- | --- |
| Visitor | none | Home, search, hotel details, login, sign up |
| Guest | `GUEST` | All of the above, plus profile, saved guests, booking, my bookings |
| Hotel manager | `GUEST` and `HOTEL_MANAGER` | All of the above, plus the manager area |

- A user can have several roles. A manager keeps every guest feature. There is no admin role; do not invent one.
- Everyone signs up as `GUEST`. `POST /users/hotel-manager` adds `HOTEL_MANAGER`; the same token works at once, so load the profile again. A first manager can also be created by the backend settings.
- `GET /users/profile` returns `roles` (such as `["GUEST", "HOTEL_MANAGER"]`) and `permissions` (such as `["BOOKING_CREATE", "HOTEL_WRITE"]`). Load it after login and after a refresh. Use roles for pages and permissions for buttons. Take both lists from the generated types and keep the check in one `useAuth` hook. Do not read roles from the token.
- Use one `ProtectedRoute` with an optional required role. Without a login, go to login and come back afterwards. With the wrong role, show a "no access" page that offers to become a hotel manager. Wait for the role check before deciding, so pages do not flash.
- Show menu items and buttons by role. This is only for convenience: the backend decides. Handle a 403 from any call.
- A manager can open only their own hotels, and a guest only their own bookings. The backend answers 403 for others.

## Pages

- Visitor: home with search (city, dates, rooms), paged results, hotel details with rooms and prices (`price` null means not available), login, sign up.
- Guest: profile, saved guests, my bookings, booking flow, cancel booking, become a hotel manager.
- Manager: hotels, rooms, activate hotel, inventory calendar (close dates, surge factor), hotel bookings, revenue report.

## Booking flow

1. `POST /bookings/init`. Rooms are held for 10 minutes: show a countdown to `expiresAt`.
2. `POST /bookings/{id}/addGuests` with a JSON array of guest IDs. The limit is room capacity × rooms.
3. `POST /bookings/{id}/payments`, then redirect to `sessionUrl` (Stripe).
4. Stripe returns to `/payments/:bookingId/status` whether the user paid or not. Build that page: ask `GET /bookings/{id}/status` every 2 seconds for up to 1 minute. Show success only for `CONFIRMED`. Otherwise say that it is still pending and offer to pay again.

Only `CONFIRMED` bookings can be cancelled, and only before the check-in date.

## Rules

- Stays are 1 to 90 nights. The check-out day is not charged. Prices are in INR.
- Send dates as `YYYY-MM-DD` in local time, never through `toISOString()`.
- Strict TypeScript, no `any`. Organise by feature. Small components.
- Every page handles loading, empty and error states, works on mobile and can be used with the keyboard.
- Clean, modern look with one accent colour. No fake data.

## How to work

Show me a short plan and the folder structure first and wait for my OK. Then build one feature at a time: login and roles, search, booking, guest pages, manager pages. After each one, run the type check, lint, tests and build, and try it against the running backend. Test the roles as visitor, guest and manager. Tell me what you did not test.
