# Backend Engineering Standard: Java and Spring Boot

Read this before you plan, write, review or test backend code in this repository.

- Order of authority: the user's instruction, then the project spec, then this file, then the existing code style.
- New code must follow this file. If old code breaks a rule, report it. Do not refactor it unless asked.
- If you must break a rule, say which one and why.

## 1. Stack

| Area | Use | Never use |
|---|---|---|
| Java | 21 LTS | Preview features |
| Spring Boot | Latest stable 4.x (4.2.x in December 2026) with `spring-boot-starter-webmvc` | 3.x. Also 4.0.x: free support ends 31 Dec 2026 |
| Build | The tool already in the repo | Switching between Maven and Gradle unasked |
| Database | PostgreSQL with Spring Data JPA | H2, not even in tests |
| Migrations | Flyway with `spring-boot-starter-flyway` | `ddl-auto=update` or `create` |
| DTOs | Java `record` named `*Request`, `*Response`, `*Summary` | Classes, `@Data`, any `Dto` or `DTO` suffix |
| Mapping | MapStruct, latest stable (1.6.3) | ModelMapper, hand-written field copying |
| Injection | `@RequiredArgsConstructor` with `private final` fields | `@Autowired` on fields |
| Errors | `ProblemDetail` (RFC 9457) | Custom error or success envelopes |
| JWT | Spring Security OAuth2 resource server (`JwtEncoder`, `JwtDecoder`) | A hand-written JWT filter |
| HTTP client | `RestClient` with timeouts set | `RestTemplate` |
| Tests | JUnit 6, Mockito, MockMvc, Testcontainers 2 | `@MockBean` (removed), `TestRestTemplate` (deprecated) |
| API docs | springdoc-openapi 3.x | Hand-written endpoint lists |

- Do not set a version for a library that Spring Boot manages. Do not add a dependency without saying why it is needed.
- Annotation processors, in this order: `lombok`, `lombok-mapstruct-binding`, `mapstruct-processor`. Keep `mapstruct` and `mapstruct-processor` on the same version.

## 2. Packages

```text
com.company.project
├── config/        Spring configuration only
├── controller/    HTTP only                     controller/booking, controller/auth
├── dto/           request and response records   dto/booking, dto/auth
├── entity/        JPA entities                  entity/enums
├── exception/     exceptions and GlobalExceptionHandler
├── mapper/        MapStruct interfaces
├── repository/    Spring Data interfaces
├── security/      authentication and permission checks
├── service/       interfaces only                BookingService
│   └── impl/      implementations                BookingServiceImpl
└── integration/   outside systems (payment, email, storage), only when needed
```

- Controllers call services. Services call repositories. A controller never uses a repository or an entity.
- Every service has an interface in `service/` and its class in `service/impl/`, named `XxxService` and `XxxServiceImpl`. No exceptions.
- Use `util/` only for stateless helpers that several features share. Do not create empty packages or placeholder classes.

## 3. API design

**URLs**
- Use `/api/v1/` plus plural kebab-case nouns: `/api/v1/bookings/{bookingId}/guests`. Nest two resources at most.
- Put `/api/v1` in the class-level `@RequestMapping`, not in `server.servlet.context-path`.
- Send data in the body, not the path. Wrong: `PUT /cart/products/5/quantity/3`. Right: `PATCH /api/v1/cart/items/5` with `{"quantity": 3}`.
- Filter, sort and page with query parameters: `GET /api/v1/products?category=books&page=0&size=20&sort=price,asc`.
- For an action that is not plain CRUD, end with one verb: `POST /api/v1/bookings/{id}/cancel`.
- Do not copy the same endpoint for each role. Keep one endpoint and check the permission.

**Status codes**

| Code | When |
|---|---|
| 200 | `GET`, `PUT`, `PATCH`, or an action that returns data |
| 201 | `POST` created a resource. Send a `Location` header and the new resource |
| 204 | `DELETE`, or an action that returns nothing |
| 400 | Bad JSON, failed validation, or input that breaks a rule on its own |
| 401 | Not signed in, or the token is bad or expired |
| 403 | Signed in, but the role is not allowed |
| 404 | The resource does not exist, or it belongs to another user |
| 409 | Duplicate, wrong current state, or outdated version |
| 429 | Too many requests. Apply to login, signup, OTP and password reset |
| 500 | Unexpected failure only |

**Bodies**
- Return the resource directly. No `{success, message, data}` wrapper.
- Return a typed `ResponseEntity<T>`. Never return an entity, `Page`, `Map`, `Object`, `ResponseEntity<?>` or a plain `String`.
- Use camelCase JSON, `Instant` in UTC for times, `LocalDate` for dates, `BigDecimal` plus a currency code for money, and `UPPER_SNAKE_CASE` text for enums.
- Every list that can grow returns `PageResponse<T>`. Default size 20, maximum 100. Accept only named sort fields, and add `id` as the last sort so page order is stable.
- In `PATCH`, a missing or null field means "do not change". If a field can be cleared, define that in the API spec first.
- For payments, orders and bookings, accept an `Idempotency-Key` header. Store it with a unique constraint and return the first result on a retry.
- Inside v1, only add optional fields. Removing, renaming or changing the type of a field needs v2.

```java
@RestController
@RequestMapping("/api/v1/bookings")
@RequiredArgsConstructor
public class BookingController {

    private final BookingService bookingService;

    @PostMapping
    public ResponseEntity<BookingResponse> create(@Valid @RequestBody CreateBookingRequest request) {
        BookingResponse booking = bookingService.create(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(booking.id()).toUri();
        return ResponseEntity.created(location).body(booking);
    }
}
```

## 4. DTOs and mapping

```java
public record CreateBookingRequest(
        @NotNull Long roomId,
        @NotNull @FutureOrPresent LocalDate checkIn,
        @NotNull @Future LocalDate checkOut,
        @NotNull @Positive Integer rooms
) {}

public record PageResponse<T>(List<T> items, int page, int size, long totalItems, int totalPages) {
    public static <T> PageResponse<T> from(Page<T> p) {
        return new PageResponse<>(p.getContent(), p.getNumber(), p.getSize(), p.getTotalElements(), p.getTotalPages());
    }
}

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface BookingMapper {
    @Mapping(target = "roomId", source = "room.id")
    BookingResponse toResponse(Booking booking);
}
```

- Every `@RequestBody` has `@Valid`. Every nested object or list inside a request has `@Valid` too.
- Give every text field a `@Size` maximum. Use wrapper types with `@NotNull`, so a missing number is an error and not `0`.
- Use separate records for create, update and response.
- Never accept values the server controls: the owner, the caller's own role, payment status, timestamps, or the price and total of an order.
- A response never contains a password, hash or internal flag. Only auth responses contain tokens.
- Keep `unmappedTargetPolicy = ERROR` on every mapper, so a forgotten field fails the build and does not return `null`.
- Mappers contain no repository calls and no business rules.

## 5. Errors

Every error uses this one shape. Clients read `code`, never the text. Spring may also add the standard `type` field.

```json
{
  "title": "Bad Request",
  "status": 400,
  "detail": "Some fields are not valid.",
  "code": "VALIDATION_FAILED",
  "requestId": "7f3c9a1e",
  "errors": [{ "field": "checkIn", "message": "must not be null" }]
}
```

`ApiException` is an abstract `RuntimeException` with `status` and `code`. Extend it with `ResourceNotFoundException`, `BadRequestException`, `ConflictException` and `ForbiddenException`. Do not create one class per message. `FieldViolation` is a record with `field` and `message`.

```java
@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

    @ExceptionHandler(ApiException.class)
    ProblemDetail handleApi(ApiException ex) {
        return problem(ex.getStatus(), ex.getCode(), ex.getMessage());
    }

    @ExceptionHandler(Exception.class)
    ProblemDetail handleUnexpected(Exception ex) {
        log.error("Unexpected error", ex);
        return problem(HttpStatus.INTERNAL_SERVER_ERROR, "INTERNAL_ERROR", "Something went wrong.");
    }

    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(MethodArgumentNotValidException ex,
            HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        ProblemDetail body = problem(status, "VALIDATION_FAILED", "Some fields are not valid.");
        body.setProperty("errors", ex.getBindingResult().getFieldErrors().stream()
                .map(e -> new FieldViolation(e.getField(), e.getDefaultMessage())).toList());
        return handleExceptionInternal(ex, body, headers, status, request);
    }

    private ProblemDetail problem(HttpStatusCode status, String code, String detail) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, detail);
        problem.setProperty("code", code);
        problem.setProperty("requestId", MDC.get("requestId"));
        return problem;
    }
}
```

- Add handlers in the same style for:
  - `AuthenticationException`: 401 `UNAUTHENTICATED`
  - `AccessDeniedException`: 403 `FORBIDDEN`. Without it, the `Exception` handler turns a failed `@PreAuthorize` into a 500.
  - `DataIntegrityViolationException` and `OptimisticLockingFailureException`: 409 `DATA_CONFLICT`, logged at `warn`
- Override `createResponseEntity` as well, to add `code` and `requestId` to Spring's own errors (bad JSON, wrong type, unknown URL).
- Handle `HandlerMethodValidationException` in the same shape. Spring throws it when constraints sit directly on `@RequestParam` or `@PathVariable`.
- Never send a stack trace, SQL, class name or raw exception message to the client.
- Log an error once, in this class. Do not catch an exception only to log it and throw it again.

## 6. Services and transactions

```java
public interface BookingService {
    BookingResponse create(CreateBookingRequest request);
}

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class BookingServiceImpl implements BookingService {

    private final BookingRepository bookingRepository;
    private final RoomRepository roomRepository;
    private final PricingService pricingService;
    private final BookingMapper bookingMapper;
    private final CurrentUser currentUser;

    @Override
    @Transactional
    public BookingResponse create(CreateBookingRequest request) {
        Room room = roomRepository.findById(request.roomId())
                .orElseThrow(() -> new ResourceNotFoundException("ROOM_NOT_FOUND", "Room not found."));
        Booking booking = Booking.builder()
                .room(room)
                .userId(currentUser.id())
                .checkIn(request.checkIn())
                .checkOut(request.checkOut())
                .rooms(request.rooms())
                .status(BookingStatus.RESERVED)
                .totalPrice(pricingService.totalFor(request))
                .build();
        return bookingMapper.toResponse(bookingRepository.save(booking));
    }
}
```

- The interface takes and returns DTOs or simple types, never entities or SDK types. Inject the interface everywhere, never the `Impl`.
- Spring annotations go on the `Impl`, not on the interface.
- Put `@Transactional(readOnly = true)` on the `Impl` class and `@Transactional` on each method that writes.
- Never call a payment gateway, email, storage or any other network service inside a database transaction. Save first, commit, then call.
- Read the current user from the security context through one `CurrentUser` component in `security/`, never from the request.
- Load data together with its owner: `findByIdAndUserId(id, userId)`. If it is empty, throw `ResourceNotFoundException`.
- Calculate prices, totals and status changes on the server.
- Throw an `ApiException` subclass for expected failures. Never throw a bare `RuntimeException`.

## 7. SOLID and design patterns

| Principle | What it means here |
|---|---|
| Single responsibility | One service per use-case area. Split it when it does unrelated jobs or needs more than about 7 dependencies |
| Open/closed | Add a new payment type or discount as a new class, not as another `if` or `switch` branch |
| Liskov substitution | Every implementation keeps the promise of its interface. Never throw `UnsupportedOperationException` |
| Interface segregation | Keep interfaces small. `AuthService` and `UserService`, not one large `UserService` |
| Dependency inversion | Depend on `PaymentGateway`, not on Stripe classes |

| Pattern | Use it when | Example |
|---|---|---|
| Builder | An object has more than 3 fields, or optional ones | `Booking.builder()` with Lombok |
| Strategy | One step has several versions, chosen at runtime | `PaymentStrategy` for card, UPI and wallet |
| Decorator | Rules are added on top of each other | Base price, then surge, then holiday |
| Factory | The input decides which class to use | `PaymentStrategyFactory.get(type)` |
| Adapter | You call an outside system | `StripePaymentGateway implements PaymentGateway`, in `integration/` |
| Observer | Something must happen after a save, such as an email | `@TransactionalEventListener`, which runs after commit |
| State rules | A status may only change in certain ways | `BookingStatus.canMoveTo(next)` |
| Specification | A search has many optional filters | `Specification<Product>` |

- Always use: service interface with `Impl`, constructor injection, repository, DTO records, mapper, and builder for entities.
- Use the other patterns only when the project has that problem now: two real versions, stacked rules, or an outside system. In your plan, name the pattern and the problem it solves.
- Spring beans are already singletons. Do not write your own singleton, and keep no changing data in bean fields.
- Prefer composition. Do not build class hierarchies to share code.
- Builder on an entity: `@Getter @Builder @NoArgsConstructor(access = PROTECTED) @AllArgsConstructor(access = PRIVATE)`.
- Put `@Builder.Default` on every builder field that has a default value. Without it, the builder ignores the default and sets `null`, `0` or `false`.
- Use the builder when the service sets values. Use MapStruct when fields are only copied. Do not add builders to request records.

## 8. Database and entities

- Every schema change is a new Flyway file: `V3__add_booking_status.sql`. Never edit a migration that has already run.
- Set `spring.jpa.open-in-view=false` and `spring.jpa.hibernate.ddl-auto=validate`.
- Set `fetch = FetchType.LAZY` on every `@ManyToOne` and `@OneToOne`. Their default is eager.
- Avoid N+1 queries: use `JOIN FETCH`, `@EntityGraph` or a projection. Do not page over a collection `JOIN FETCH`.
- Enforce uniqueness with a database constraint, not only a check in Java.
- For stock, seats and balances, use `@Version` or a pessimistic lock, and test it with parallel requests.
- Add an index for each foreign key and each common filter or sort.
- Lookups return `Optional<T>`. Prefer derived queries, then JPQL, then native SQL. Always bind parameters.
- Entities use `@Getter` and `@Builder`, plus `@Setter` only where needed. Never use `@Data`. Use `@Enumerated(EnumType.STRING)`. Do not add broad cascades.
- Base `equals` and `hashCode` on the id, and keep them safe for Hibernate proxies.

## 9. Security

- Deny by default: list the public URLs and end with `.anyRequest().authenticated()`.
- Set both `authenticationEntryPoint` and `accessDeniedHandler`, on `exceptionHandling` and on the resource server. Pass both to the `handlerExceptionResolver` bean, so filter errors return 401 and 403 in the Section 5 shape.
- Check roles with `@PreAuthorize`. Check ownership in the query.
- Hash passwords with BCrypt or Argon2. BCrypt reads only 72 bytes, so limit the password length.
- Access tokens last about 15 minutes. Rotate refresh tokens and make them revocable.
- Cookies that hold tokens are `HttpOnly`, `Secure` and `SameSite`. Turn CSRF off only when no cookie is used for authentication.
- Verify the signature of every webhook before reading it, and handle the same event twice without a second effect.
- Login and password reset give the same answer whether or not the account exists.
- List exact CORS origins. Expose only the `health` actuator endpoint publicly.

## 10. Configuration and logging

- Secrets come from environment variables: `${STRIPE_SECRET_KEY}`, with no default value. Never commit a real key. List the names in `.env.example`.
- Group settings in a `@ConfigurationProperties` record with `@Validated`. Do not scatter `@Value`.
- Use separate `local`, `test` and `prod` profiles. Never create default users or passwords in production.
- Log with SLF4J parameters: `log.info("Booking {} confirmed", bookingId)`. No `System.out`.
- A filter creates a `requestId` for each request, puts it in the MDC and returns it as `X-Request-Id`.
- Never log passwords, tokens, cookies, card data or full request bodies.

## 11. Tests

| Test | Tools | Must cover |
|---|---|---|
| Service (`Impl`) | JUnit and Mockito, no Spring context | Business rules, wrong state, not the owner |
| Controller | `@WebMvcTest`, `MockMvcTester`, `@MockitoBean`, the real security config | Status codes, validation, error shape, 401, 403 |
| Repository | `@DataJpaTest` with Testcontainers PostgreSQL | Custom queries, constraints |
| Full flow | `@SpringBootTest`, `@AutoConfigureMockMvc`, Testcontainers | Main user journeys, migrations, parallel requests |

- Add the Boot 4 test starters: `spring-boot-starter-webmvc-test`, `-data-jpa-test`, `-security-test` and `-flyway-test`, plus `spring-boot-testcontainers`.
- Testcontainers 2 artifact names are `testcontainers-postgresql` and `testcontainers-junit-jupiter`. Connect the container with `@ServiceConnection`.
- Boot 4 moved packages. `@WebMvcTest` is in `org.springframework.boot.webmvc.test.autoconfigure`. Jackson 3 is in `tools.jackson`, but its annotations stay in `com.fasterxml.jackson.annotation`. Check imports, do not guess them.
- Name tests by behaviour: `cancel_whenAlreadyCancelled_returns409`.
- Every bug fix starts with a test that fails. No `Thread.sleep`. Inject `Clock` instead of calling `now()`.

## 12. How to work

1. **Read** this file, the build file, and the code and tests near the change.
2. **Specify** the endpoint, request, response, error codes, permissions, schema change and any design pattern. Ask if a business rule is unclear.
3. **Test first.** Write the tests and see them fail for the right reason.
4. **Build** the smallest complete change. Add nothing "just in case".
5. **Attack it:** null and huge input, another user's id, a repeated request, two requests at once, and a failure halfway.
6. **Verify** with the full build. Never claim a pass you did not see, and never weaken a test to get one.
7. **Review** your change against this file. Every new endpoint needs correct status codes, `@Valid`, a permission check, OpenAPI docs, and a test that another user's data returns 404.
8. **Report** what changed, the commands you ran with their real results, any broken rule, and any remaining risk.
9. **Commit** only when asked, one purpose per commit: `feat:`, `fix:`, `test:`, `refactor:`, `docs:`.