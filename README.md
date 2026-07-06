# Airline Ticketing System — Backend

A backend for a **single-airline** reservation system: flight schedule management (back office),
flight search, seat inventory, seat-consistent booking, and cancellation. Bookings are supported
for up to **365 days** from the current date.

Built with **Java 21 · Spring Boot 3.3 · PostgreSQL 16 · Flyway · Maven**, in a clean layered
architecture (Controller → Service → Repository) with database-enforced seat integrity and a
documented pessimistic-locking concurrency strategy.

---

## Table of contents

- [Quick start (Docker — no local Java needed)](#quick-start-docker--no-local-java-needed)
- [Run locally with Maven](#run-locally-with-maven)
- [Database initialization](#database-initialization)
- [API reference](#api-reference)
- [Try it in 30 seconds](#try-it-in-30-seconds)
- [Design decisions](#design-decisions)
- [Flight generation strategy](#flight-generation-strategy)
- [Search algorithm](#search-algorithm)
- [Booking algorithm & concurrency](#booking-algorithm--concurrency)
- [Cancellation algorithm](#cancellation-algorithm)
- [Testing](#testing)
- [Project layout](#project-layout)
- [Assumptions](#assumptions)

---

## Quick start (Docker — no local Java needed)

Requires only **Docker** + **Docker Compose**.

```bash
docker compose up --build
```

This builds the app (multi-stage Maven build inside Docker), starts PostgreSQL, waits for it to be
healthy, runs Flyway migrations (schema + seed data), and serves the API.

- API base:        http://localhost:8080
- Swagger UI:      http://localhost:8080/swagger-ui.html
- OpenAPI JSON:    http://localhost:8080/v3/api-docs

Run the guided demo against it (from another terminal):

```bash
pwsh ./scripts/demo.ps1        # Windows / PowerShell
./scripts/demo.sh              # macOS / Linux (needs curl + jq)
```

Tear down (and wipe the DB volume):

```bash
docker compose down -v
```

## Run locally with Maven

Requires **JDK 21** and a reachable **PostgreSQL 16**. You can start just the database with Docker:

```bash
docker compose up -d db
```

Then run the app (connection defaults point at `localhost:5432`, db/user/pass all `airline`):

```bash
mvn spring-boot:run
```

Override connection settings via environment variables if needed:

```bash
DB_URL=jdbc:postgresql://localhost:5432/airline DB_USERNAME=airline DB_PASSWORD=airline mvn spring-boot:run
```

Build an executable jar:

```bash
mvn clean package
java -jar target/ticketing-1.0.0.jar
```

## Database initialization

**Automatic.** [Flyway](https://flywaydb.org) runs on startup and applies, in order:

| Migration | Purpose |
|-----------|---------|
| `V1__initial_schema.sql` | All tables, keys, constraints, and indexes (incl. the partial unique index that guarantees seat integrity). |
| `V2__seed_reference_data.sql` | 10 airports, 4 aircraft, and 12 flight schedules with varied days of operation. |

Migrations live in [`src/main/resources/db/migration`](src/main/resources/db/migration) (the
executable source of truth) and are mirrored under [`db/migrations`](db/migrations). A consolidated,
human-readable schema is in [`db/schema.sql`](db/schema.sql). The schema is owned **entirely** by
Flyway (`ddl-auto=none`); the application never issues DDL, so the database is always in a known,
versioned state.

No seed **bookings** are inserted by SQL on purpose: bookings are created through the API so they
exercise the real locking/transaction path. Use the demo scripts to populate live booking data.

---

## API reference

Base path: `/api`. All request/response bodies are JSON. Times are UTC.

### Reference data (read-only)

| Method & path | Description |
|---|---|
| `GET /api/airports` | List seeded airports. |
| `GET /api/aircraft` | List seeded aircraft and their seat configuration. |

### Back office — schedules

| Method & path | Description |
|---|---|
| `POST /api/admin/schedules` | Create a flight schedule. |
| `GET /api/admin/schedules` | List all schedules. |
| `GET /api/admin/schedules/{id}` | Get one schedule. |

`POST /api/admin/schedules` body:

```json
{
  "flightNumber": "XY101",
  "sourceAirportCode": "DXB",
  "destinationAirportCode": "LHR",
  "departureTime": "09:30",
  "arrivalTime": "13:45",
  "arrivalDayOffset": 0,
  "aircraftId": 1,
  "daysOfOperation": ["MONDAY", "WEDNESDAY", "FRIDAY"]
}
```

### Customer — search & seat map

| Method & path | Description |
|---|---|
| `GET /api/flights/search?source=DXB&destination=LHR&date=2026-07-13` | Flights operating on the given date, with available-seat counts. |
| `GET /api/flights/{scheduleId}/seatmap?date=2026-07-13` | Real-time seat map (each seat `AVAILABLE` or `BOOKED`). |

### Customer — booking

| Method & path | Description |
|---|---|
| `POST /api/bookings` | Create a booking. `201` on success, `409` if a seat is already taken. |
| `GET /api/bookings/{pnr}` | Look up a booking by reference. |
| `POST /api/bookings/{pnr}/cancel` | Cancel a booking and release its seats (idempotent). |

`POST /api/bookings` body — a flight instance is identified by `(scheduleId, flightDate)`:

```json
{
  "scheduleId": 3,
  "flightDate": "2026-07-13",
  "passengers": [
    { "name": "Alice Traveler", "seat": "1A" },
    { "name": "Bob Traveler",   "seat": "1B" }
  ]
}
```

Successful response:

```json
{
  "pnr": "7F3KQ2",
  "flightNumber": "XY201",
  "flightDate": "2026-07-13",
  "sourceAirportCode": "DXB",
  "destinationAirportCode": "JFK",
  "passengerCount": 2,
  "seats": [
    { "seat": "1A", "passengerName": "Alice Traveler", "status": "BOOKED" },
    { "seat": "1B", "passengerName": "Bob Traveler",   "status": "BOOKED" }
  ],
  "status": "CONFIRMED",
  "createdAt": "2026-07-06T10:15:30Z",
  "cancelledAt": null
}
```

### Error format

All errors share one shape and use appropriate status codes
(`400` validation, `404` not found, `409` seat conflict):

```json
{
  "timestamp": "2026-07-06T10:16:00Z",
  "status": 409,
  "error": "Conflict",
  "message": "Seat(s) already booked: 1A",
  "path": "/api/bookings",
  "details": ["1A"]
}
```

---

## Try it in 30 seconds

```bash
# 1. Find a daily flight and a date
curl "http://localhost:8080/api/flights/search?source=DXB&destination=JFK&date=2026-07-13"

# 2. Book a seat (scheduleId 3 = XY201)
curl -X POST http://localhost:8080/api/bookings -H 'Content-Type: application/json' -d '{
  "scheduleId": 3, "flightDate": "2026-07-13",
  "passengers": [{"name":"Alice","seat":"1A"}] }'

# 3. See it on the seat map, then cancel with the returned PNR
curl "http://localhost:8080/api/flights/3/seatmap?date=2026-07-13"
curl -X POST http://localhost:8080/api/bookings/<PNR>/cancel
```

Or run the full scripted walkthrough: [`scripts/demo.ps1`](scripts/demo.ps1) /
[`scripts/demo.sh`](scripts/demo.sh). Ready-to-send requests are in
[`scripts/api-examples.http`](scripts/api-examples.http).

---

## Design decisions

- **Layered / clean architecture.** `web` (controllers, DTOs, exception handling) → `service`
  (business logic, transaction boundaries) → `repository` (Spring Data JPA) → `domain` (entities).
  HTTP concerns never leak into services; persistence concerns never leak into controllers.
- **DTOs at the edges.** Requests/responses are Java `record`s with Bean Validation; entities are
  never exposed directly. Mapping lives in the DTOs' `from(...)` factories.
- **Schema owned entirely by Flyway.** Versioned migrations are the single source of truth; the app
  runs with `ddl-auto=none` and never emits DDL, so the database is always in a known, versioned state.
- **Integrity pushed into the database.** The most important invariant — one booked seat per flight —
  is enforced by a **partial unique index**, not just application code, so it holds even under bugs
  or race conditions.
- **UTC everywhere.** All timestamps are stored as `timestamptz`; Hibernate is pinned to UTC.
  Time-zone conversion is out of scope.
- **Testability.** Time is injected via a `Clock`; pure logic (seat maps, booking window) is
  unit-tested without Spring; concurrency is proven against a real PostgreSQL via Testcontainers.

## Flight generation strategy

**Hybrid = dynamic derivation + lazy materialization.** A schedule is a template; instances are not
pre-generated for all 365 days.

- **Search and seat maps derive instances on the fly** from schedules — no rows are written just to
  browse. A flight "exists" for a date if the schedule operates on that weekday and the date is
  within the booking window.
- **A `flight_instance` row is materialized lazily** — created the first time someone books that
  `(schedule, date)`. This gives bookings a concrete row to lock and to hang seat records off,
  while keeping the table small (only flights with real activity) and immune to schedules added
  later.

Trade-off vs. the alternatives: full materialization would write ~schedules × 365 rows up front
(most never booked) and must backfill on every new schedule; fully dynamic avoids all rows but has
no stable target to lock for concurrency. The hybrid keeps the best of both. See
[`hld/architecture.md`](hld/architecture.md) for the sequence.

## Search algorithm

Given `source`, `destination`, `date`:

1. **Validate** the date is within `[today, today + 365]` (UTC).
2. **Match schedules** with one indexed query: same source and destination **and** the date's
   weekday is in the schedule's days of operation
   (`:dayOfWeek MEMBER OF s.daysOfOperation` — portable JPQL over the `schedule_day_of_operation`
   table). Only operating flights are returned.
3. **Compute availability** per flight as `aircraft.capacity − (count of BOOKED seats for that
   schedule+date)`. The count query returns `0` when the instance hasn't been materialized, so
   un-booked flights correctly show full availability without forcing a write.

Seat labels are derived from the aircraft's `(rows, letters)` — e.g. 30 rows × `ABCDEF` → `1A…30F`.

## Booking algorithm & concurrency

`POST /api/bookings` runs in a **single transaction**:

1. **Load & validate** — schedule exists; date in window; schedule operates that weekday; every
   requested seat is a valid label for the aircraft; no duplicate seats in the request.
2. **Materialize the instance** via a race-safe get-or-create
   (`INSERT … ON CONFLICT (schedule_id, flight_date) DO NOTHING`, then read back). Two concurrent
   first-time bookings can't both create the row and neither aborts — one inserts, the other is a
   no-op, and both proceed with the same committed instance.
3. **Acquire a pessimistic write lock** on the flight instance row
   (`SELECT … FOR UPDATE`). This **serializes all seat selection for that flight**: any concurrent
   booking for the same flight blocks here until the current one commits.
4. **Conflict check under the lock** — of the requested seats, are any already `BOOKED`? If so,
   roll back with **409 Conflict**.
5. **Create** the booking (unique 6-char PNR) and its `booking_seat` rows, then commit.

**Two layers guarantee seat consistency:**

| Layer | Mechanism | Role |
|---|---|---|
| Application | `SELECT … FOR UPDATE` on `flight_instance` | Serializes seat selection per flight; makes "check then insert" atomic. |
| Database | Partial unique index `(flight_instance_id, seat_label) WHERE status='BOOKED'` | Physically prevents double-booking regardless of application logic — defense in depth. |

If the DB backstop ever fires, it surfaces as `409`, never `500`. **Proven by
`BookingConcurrencyIntegrationTest`: 12 threads racing for one seat yield exactly one success and
eleven conflicts.**

Why pessimistic over optimistic locking: seat contention on a hot flight is a genuine
write-write conflict, and blocking briefly is cheaper and simpler than an optimistic retry storm.
The DB unique index still provides the correctness guarantee either way.

## Cancellation algorithm

`POST /api/bookings/{pnr}/cancel` runs in a **single transaction**:

1. **Look up** the booking by PNR (`404` if unknown).
2. **Idempotency** — if already `CANCELLED`, return current state (no error).
3. **Release** — set the booking to `CANCELLED` (stamp `cancelledAt`) and flip each held
   `booking_seat` from `BOOKED` to `RELEASED`.

Because the partial unique index only covers `BOOKED` rows, releasing a seat immediately frees it
for re-booking, while the `RELEASED` row remains as an audit trail. Refund processing is out of scope.

## Testing

```bash
mvn verify        # unit + integration (integration needs Docker for Testcontainers)
```

See [`tests/README.md`](tests/README.md) for the full matrix. Highlights: pure unit tests for seat
math and the booking window; a full HTTP lifecycle test; and the concurrency test described above.

## Project layout

```
.
├── README.md
├── pom.xml                       # Maven build (JDK 21, Spring Boot 3.3)
├── Dockerfile                    # multi-stage build; no local JDK required
├── docker-compose.yml            # app + PostgreSQL
├── hld/architecture.md           # High-Level Design (+ diagrams/)
├── lld/design.md                 # Low-Level Design
├── db/
│   ├── schema.sql                # consolidated DDL (reference / ER)
│   └── migrations/               # copy of the Flyway migrations
├── scripts/                      # demo.ps1, demo.sh, api-examples.http
├── src/main/java/com/airline/ticketing/
│   ├── domain/                   # JPA entities + enums
│   ├── repository/               # Spring Data repositories
│   ├── service/                  # business logic & transactions
│   ├── web/                      # controllers + global exception handler
│   ├── dto/                      # request/response records
│   └── config/                   # Clock, OpenAPI
├── src/main/resources/
│   ├── application.yml
│   └── db/migration/             # V1 schema, V2 seed (Flyway source of truth)
└── src/test/java/…               # unit + Testcontainers integration tests
```

## Assumptions

- Single airline; airports and aircraft are preloaded (CRUD out of scope).
- One seat belongs to at most one active booking; one booking is for a single flight instance.
- Seat maps are fixed per aircraft; schedules are immutable after creation.
- Booking window is `[today, today + 365 days]` (UTC).
- All timestamps stored in UTC; time-zone conversion is out of scope.
- A schedule's `flight_number` is unique (a number identifies one route/template).
- Overnight/multi-day flights are modelled with `arrivalDayOffset` (arrival = departure date + offset).
- Passenger data is minimal (name only); no passenger validation is performed.
- Authentication/authorization, payments, and refunds are out of scope (treated as black boxes).
- Flight-instance cancellation by the airline is modelled in the schema but not exposed via API.
