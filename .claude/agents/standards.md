# BookingSystem engineering standard

Read this before changing backend code. A direct instruction from the user comes first, then `CLAUDE.md` and `.claude/rules/`, then this file.

## Stack

Java 21, Spring Boot 4.2, Gradle, PostgreSQL, Flyway, MapStruct, Lombok, Stripe, springdoc 3, Testcontainers 2.

- Let Spring Boot manage versions. Say why before adding a dependency.
- Boot 4 moved packages and uses Jackson 3 (`tools.jackson`). Check imports against the official docs; don't guess from Boot 3 examples.
- Don't use: H2, ModelMapper, `RestTemplate`, `@Data`, field `@Autowired`, `@MockBean`.

## Packages

| Package | Holds |
| --- | --- |
| `controller` | HTTP only; no subpackages |
| `service`, `service.impl` | Interfaces; `XxxServiceImpl`, helpers and jobs |
| `integration.<system>` | Outside systems, such as Stripe |
| `security` | `constants`, `filter`, `jwt`, `service`, `user` |
| `repository`, `entity`, `mapper` | Data access, JPA entities, MapStruct |
| `dto.<area>`, `dto.validation` | Records; own constraints |
| `config`, `util` | Configuration, stateless helpers |
| `exception` | Exceptions, `GlobalExceptionHandler`, `GlobalResponseHandler` |

Controllers call services, services call repositories. Entities never leave the service layer. Don't create empty packages or classes.

## API

- Paths have no `/api/v1`; the context path adds it.
- Every endpoint returns `ResponseEntity<XxxResponse>`, or `ResponseEntity<Void>` without a body, and has `@Operation(summary, tags)`. Add `@ApiResponse` for 201 and 204, because springdoc cannot see them in the `ResponseEntity`.
- `GlobalResponseHandler` adds the envelope `{timeStamp, data, error}`; never build it in a controller.
- 200 with data, 201 created, 204 without a body.
- 400 invalid input, 401 not signed in, 403 wrong role or someone else's data, 404 missing, 409 wrong state or conflict, 502 Stripe failed.
- Throw `ResourceNotFoundException`, `ConflictException` or `AccessDeniedException`. `GlobalExceptionHandler` does the rest. Never send SQL, class names or provider messages to the client.
- Don't rename or remove a path or field without asking; clients depend on them.

## Requests

- One record per request and per response: `XxxRequest`, `XxxResponse`.
- `@Valid` on every body and nested object.
- Text: `@Size` and `@NoNullCharacters`. Dates: `@StorableDate`. Numbers: wrapper type, `@NotNull`, upper and lower bound.
- Never accept an owner, role, status, price or total from the client.
- Get the caller from `CurrentUser`, never from the request.

## Services and data

- `@RequiredArgsConstructor` with `private final` fields.
- `@Transactional` on methods that write, `readOnly = true` on those that read.
- Check ownership through `HotelOwnership` and `BookingOwnership`.
- Never call Stripe inside a transaction: save, commit, call. Give every Stripe write an idempotency key.
- Lock before you check. Lock the booking first, then inventory in date order. Never save an `Inventory` entity.
- Let database constraints decide conflicts, and turn the violation into 409.
- `BigDecimal` for money, `Instant` for times, the injected `Clock` for now.
- Every schema change is a new Flyway file. Never edit one that has run.
- Associations are `LAZY`. Load lists with `@EntityGraph` or a fetch join.
- Add a pattern only for a problem that exists now. In use: strategy for prices, adapter for Stripe.

## Security

- `SecurityConfig` lists open paths and denies the rest. Add new top-level paths there.
- Every protected endpoint has `@PreAuthorize("hasAuthority('…')")` with one value of `Permission`. Give new permissions to roles in `Role`. Ownership is checked in the service as well.
- `JwtAuthFilter` checks tokens. This is the owner's choice; don't replace it with the resource server.
- Secrets come from environment variables. Never log or return secrets, tokens, passwords or card data.
- Verify a webhook signature before reading the body. Handling an event twice must change nothing.

## Tests

- Write the test first and see it fail for the right reason.
- Test through HTTP with `AcceptanceTest`, `BookingFixture` or `PaymentFixture`. Use plain JUnit for pure logic, and `FakeStripe` for the Stripe client.
- Cover: happy path, invalid input, limits, no login, another user, wrong state, the same request twice, and parallel requests where counts or money change.
- After the test passes, break the code on purpose and check that a test fails.
- Never skip or weaken a test. No `Thread.sleep`.

## Done means

1. `./gradlew build` passes.
2. The Postman workflow passes if the API changed.
3. `docs/` matches the code.
4. The report says what ran, what did not, and what remains risky.
