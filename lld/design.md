# Low-Level Design — Airline Ticketing System

Companion to the [HLD](../hld/architecture.md). Covers modules, classes, service contracts, API
details, validation, error handling, and transaction boundaries.

## 1. Modules (packages)

```
com.airline.ticketing
├── domain        Entities + enums (the shared model)
├── repository    Spring Data JPA interfaces
├── service       Use cases, business rules, transaction boundaries
├── web           REST controllers + GlobalExceptionHandler
├── dto           Request/response records (API contract)
└── config        Clock bean, OpenAPI metadata
```

Dependency direction is strictly inward: `web → service → repository → domain`. `dto` is used by
`web` (and populated from `domain`); `domain` depends on nothing project-specific.

## 2. Domain entities

| Entity | Table | Notable fields / rules |
|---|---|---|
| `Airport` | `airport` | PK = IATA `code`. Reference data. |
| `Aircraft` | `aircraft` | `seatRows`, `seatLetters`; `getCapacity() = rows × letters`. |
| `FlightSchedule` | `flight_schedule` | Unique `flightNumber`; `@ManyToOne` source/dest/aircraft; `daysOfOperation` as `@ElementCollection<DayOfWeek>`; `arrivalDayOffset`; `operatesOn(date)`. |
| `FlightInstance` | `flight_instance` | Unique `(schedule, flightDate)`; `status`; lazily created. |
| `Booking` | `booking` | Unique `pnr`; `status`; `createdAt`/`cancelledAt`; `@OneToMany` seats (cascade all); `cancel()` releases seats. |
| `BookingSeat` | `booking_seat` | `seatLabel`, `passengerName`, `status`; denormalized `flightInstance` for the partial unique index; `release()`. |

Enums: `BookingStatus{CONFIRMED,CANCELLED}`, `SeatStatus{BOOKED,RELEASED}`,
`FlightInstanceStatus{SCHEDULED,CANCELLED}`.

## 3. Repositories

| Repository | Key methods |
|---|---|
| `AirportRepository` | CRUD (`JpaRepository<Airport,String>`). |
| `AircraftRepository` | CRUD. |
| `FlightScheduleRepository` | `existsByFlightNumber`, `findByFlightNumber`, `findOperatingFlights(source, dest, dayOfWeek)` (`MEMBER OF`). |
| `FlightInstanceRepository` | `findByScheduleIdAndFlightDate`, `insertIfAbsent` (native `INSERT … ON CONFLICT DO NOTHING`), **`findByIdForUpdate`** (`@Lock(PESSIMISTIC_WRITE)`). |
| `BookingRepository` | `findByPnr`, `existsByPnr`. |
| `BookingSeatRepository` | `findSeatLabelsByInstanceAndStatus`, `findHeldSeatLabels`, `countHeldSeats(schedule, date, status)`. |

## 4. Services & contracts

### `ScheduleService`
- `createSchedule(CreateScheduleRequest)` — normalizes codes; rejects same source/destination and
  duplicate flight numbers; resolves airports & aircraft (404 if missing); persists. `@Transactional`.
- `listSchedules()`, `getSchedule(id)` — read-only.

### `FlightSearchService`
- `search(source, destination, date)` — validates window; `findOperatingFlights`; availability =
  `capacity − countHeldSeats(BOOKED)`. `@Transactional(readOnly)`.

### `SeatMapService`
- `getSeatMap(scheduleId, date)` — validates window + operating day; if an instance exists, subtract
  its BOOKED labels from the full seat list; otherwise all AVAILABLE. `@Transactional(readOnly)`.

### `FlightInstanceService`
- `getOrCreate(schedule, date)` — read; if absent, `INSERT … ON CONFLICT (schedule_id, flight_date)
  DO NOTHING` then read back. The upsert never raises, so a concurrent first-time booking cannot
  abort the transaction.

### `BookingService` (core)
- `book(CreateBookingRequest)` — `@Transactional`; see §7 for the transaction script.
- `getByPnr(pnr)` — read-only; 404 if unknown.
- `cancel(pnr)` — `@Transactional`; idempotent; releases seats.

### Helpers
- `BookingWindow` — window math on an injected `Clock`.
- `SeatMapCalculator` — pure seat-label generation/validation.
- `PnrGenerator` — 6-char PNR from an unambiguous alphabet.

## 5. API contract

| Verb | Path | Request | Success | Errors |
|---|---|---|---|---|
| POST | `/api/admin/schedules` | `CreateScheduleRequest` | 201 `ScheduleResponse` | 400, 404 |
| GET | `/api/admin/schedules` | — | 200 `[ScheduleResponse]` | — |
| GET | `/api/admin/schedules/{id}` | — | 200 `ScheduleResponse` | 404 |
| GET | `/api/flights/search` | `source,destination,date` (query) | 200 `[FlightSearchResult]` | 400 |
| GET | `/api/flights/{scheduleId}/seatmap` | `date` (query) | 200 `SeatMapResponse` | 400, 404 |
| POST | `/api/bookings` | `CreateBookingRequest` | 201 `BookingResponse` | 400, 404, 409 |
| GET | `/api/bookings/{pnr}` | — | 200 `BookingResponse` | 404 |
| POST | `/api/bookings/{pnr}/cancel` | — | 200 `BookingResponse` | 404 |
| GET | `/api/airports`, `/api/aircraft` | — | 200 list | — |

DTOs are Java records under `dto/`; response DTOs expose `from(entity)` factories.

## 6. Validation

**Syntactic (Bean Validation on DTOs, → 400 with field details):**
- `CreateScheduleRequest`: non-blank flight number & airport codes; non-null times & aircraft id;
  `daysOfOperation` non-empty.
- `CreateBookingRequest`: non-null `scheduleId`/`flightDate`; ≥1 passenger; each passenger has
  non-blank `name` and `seat`.

**Semantic (in services, → 400 `ValidationException` / 404 / 409):**
- Airport/aircraft/schedule/booking existence → 404.
- `source ≠ destination`; unique flight number.
- `flightDate` within `[today, today+365]`; schedule operates that weekday.
- Every seat is a valid label for the aircraft; no duplicate seats in one request.
- Requested seat already `BOOKED` → 409.

## 7. Transaction boundaries

`BookingService.book` (single `@Transactional`):

```
BEGIN TX(book)
  load + validate (no writes)
  ── getOrCreate(schedule, date):
       SELECT instance
       if absent: INSERT ... ON CONFLICT (schedule_id, flight_date) DO NOTHING; SELECT instance
  SELECT ... FOR UPDATE flight_instance        -- pessimistic lock, held to end of TX(book)
  SELECT held seats among requested             -- conflict check under lock
  if conflict -> throw (rollback book)
  INSERT booking; INSERT booking_seat[]         -- partial unique index = final guard
COMMIT
```

`BookingService.cancel` (single `@Transactional`): load by PNR → if CONFIRMED, set CANCELLED +
release seats → persist. Idempotent when already CANCELLED. Read paths use
`@Transactional(readOnly = true)`.

Why `ON CONFLICT DO NOTHING` rather than catch-and-retry: on PostgreSQL a failed statement (e.g. a
unique-constraint violation) aborts the whole transaction, so catching the exception and re-reading
in the same transaction would fail. The upsert never raises, keeping the single booking transaction
intact while still resolving the creation race at the database level.

## 8. Error handling

`GlobalExceptionHandler` (`@RestControllerAdvice`) maps exceptions to a uniform `ErrorResponse`
`{timestamp, status, error, message, path, details}`:

| Exception | Status |
|---|---|
| `ResourceNotFoundException` | 404 |
| `ValidationException`, `MethodArgumentNotValidException`, bind/type/parse errors | 400 |
| `SeatUnavailableException` | 409 (with the offending seats in `details`) |
| `DataIntegrityViolationException` (partial-index backstop) | 409 |
| anything else | 500 (logged) |

## 9. Sequence diagrams

- Booking: [`../hld/architecture.md`](../hld/architecture.md#4-request-flow)
- Cancellation: [`../hld/diagrams/sequence-cancellation.md`](../hld/diagrams/sequence-cancellation.md)

## 10. Logging

SLF4J at INFO for meaningful state transitions (schedule created, instance materialized, booking
created, booking cancelled, seat-conflict backstop). Unexpected errors are logged at ERROR with the
request method/URI in `GlobalExceptionHandler`.
