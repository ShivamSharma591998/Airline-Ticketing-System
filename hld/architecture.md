# High-Level Design — Airline Ticketing System

> A note on format: the brief mentions `architecture.pdf`. This document uses Markdown with
> embedded [Mermaid](https://mermaid.js.org) diagrams so it renders on GitHub and can be exported
> to PDF from any Markdown viewer. Individual diagrams also live under [`diagrams/`](diagrams/).

## 1. Overview

The system is the backend of a **single-airline** reservation platform. A back office defines
recurring **flight schedules**; customers **search** flights for a date, view a **seat map**,
**book** seats, and **cancel** bookings. The booking horizon is **365 days** from today.

It is a stateless Spring Boot service backed by PostgreSQL. Correctness of the core invariant —
*a seat is sold at most once per flight* — is enforced both in the application (pessimistic
locking) and in the database (a partial unique index).

## 2. Architecture

```mermaid
flowchart TB
    Client["Client / Back office\n(REST + JSON)"]

    subgraph App["Spring Boot Application"]
        direction TB
        subgraph Web["web  (controllers, DTOs, error handling)"]
            AC["AdminScheduleController"]
            FC["FlightController"]
            BC["BookingController"]
            RC["ReferenceDataController"]
            GEH["GlobalExceptionHandler"]
        end
        subgraph Svc["service  (business logic + @Transactional)"]
            SS["ScheduleService"]
            FSS["FlightSearchService"]
            SMS["SeatMapService"]
            FIS["FlightInstanceService"]
            BS["BookingService"]
            BW["BookingWindow / PnrGenerator / SeatMapCalculator"]
        end
        subgraph Repo["repository  (Spring Data JPA)"]
            R1["Airport / Aircraft"]
            R2["FlightSchedule"]
            R3["FlightInstance (FOR UPDATE)"]
            R4["Booking / BookingSeat"]
        end
    end

    DB[("PostgreSQL 16\nFlyway-managed schema")]

    Client -->|HTTP| Web
    Web --> Svc
    Svc --> Repo
    Repo -->|JDBC| DB
```

- **web** — thin controllers; validate input shape (Bean Validation); translate exceptions to HTTP
  via a single `@RestControllerAdvice`. No business logic.
- **service** — use cases and **transaction boundaries**; all domain rules live here.
- **repository** — Spring Data JPA; the only place that touches persistence.
- **domain** — JPA entities and enums; the model the whole app shares.
- **PostgreSQL** — schema, constraints and indexes owned by Flyway; JPA validates against it.

## 3. Components

| Component | Responsibility |
|---|---|
| `AdminScheduleController` | Create/list/get flight schedules (back office). |
| `FlightController` | Flight search; real-time seat map. |
| `BookingController` | Create booking; look up by PNR; cancel. |
| `ReferenceDataController` | Read seeded airports & aircraft. |
| `ScheduleService` | Validate & persist schedules; resolve airports/aircraft. |
| `FlightSearchService` | Match operating schedules for a date; compute availability. |
| `SeatMapService` | Build the AVAILABLE/BOOKED seat map for a flight instance. |
| `FlightInstanceService` | **Lazy get-or-create** of a flight instance (nested tx). |
| `BookingService` | Booking & cancellation; **locking + transaction orchestration**. |
| `BookingWindow` | Enforce the 0–365-day window (uses an injected UTC `Clock`). |
| `SeatMapCalculator` | Derive seat labels from aircraft config (pure, unit-tested). |
| `PnrGenerator` | Generate collision-resistant 6-char PNRs. |
| `GlobalExceptionHandler` | Uniform error responses with correct status codes. |

## 4. Request flow

**Booking (the critical path):**

```mermaid
sequenceDiagram
    autonumber
    participant C as Client
    participant BC as BookingController
    participant BS as BookingService (@Transactional)
    participant FIS as FlightInstanceService
    participant DB as PostgreSQL

    C->>BC: POST /api/bookings {scheduleId, date, passengers[]}
    BC->>BS: book(request)
    BS->>DB: load schedule
    BS->>BS: validate window, operating day, seat labels
    BS->>FIS: getOrCreate(schedule, date)
    FIS->>DB: INSERT flight_instance ... ON CONFLICT DO NOTHING, then read back
    BS->>DB: SELECT ... FOR UPDATE flight_instance   %% pessimistic lock
    BS->>DB: are requested seats already BOOKED?
    alt seat taken
        BS-->>BC: SeatUnavailableException
        BC-->>C: 409 Conflict
    else all free
        BS->>DB: INSERT booking + booking_seat rows
        Note over DB: partial unique index is the final backstop
        BS-->>BC: Booking
        BC-->>C: 201 Created {pnr, seats, status}
    end
```

**Search / seat map** are read-only, never materialize an instance, and derive availability from
the seed schedules plus any existing bookings.

## 5. Data model

```mermaid
erDiagram
    AIRPORT ||--o{ FLIGHT_SCHEDULE : "source / destination"
    AIRCRAFT ||--o{ FLIGHT_SCHEDULE : "operates"
    FLIGHT_SCHEDULE ||--o{ SCHEDULE_DAY_OF_OPERATION : "runs on"
    FLIGHT_SCHEDULE ||--o{ FLIGHT_INSTANCE : "materializes"
    FLIGHT_INSTANCE ||--o{ BOOKING : "has"
    BOOKING ||--o{ BOOKING_SEAT : "holds"
    FLIGHT_INSTANCE ||--o{ BOOKING_SEAT : "assigns"

    AIRPORT { string code PK }
    AIRCRAFT { bigint id PK }
    FLIGHT_SCHEDULE { bigint id PK }
    SCHEDULE_DAY_OF_OPERATION { bigint schedule_id FK }
    FLIGHT_INSTANCE { bigint id PK }
    BOOKING { bigint id PK }
    BOOKING_SEAT { bigint id PK }
```

Full column/constraint definitions: [`../db/schema.sql`](../db/schema.sql).

## 6. Major design decisions

1. **Hybrid flight-instance generation** — derive instances dynamically for browsing; materialize a
   row lazily on first booking. Small table, no backfill on new schedules, yet a concrete row to
   lock. (§ Flight generation in the README.)
2. **Two-layer concurrency** — pessimistic `SELECT … FOR UPDATE` on the flight instance serializes
   seat selection; a **partial unique index** guarantees no double-booking even if application logic
   is bypassed.
3. **Schema owned entirely by Flyway** — versioned migrations are the single source of truth
   (`ddl-auto=none`; the app never emits DDL).
4. **Seat state via a partial unique index on `BOOKED` rows** — cancellation flips a seat to
   `RELEASED`, instantly freeing it for resale while preserving an audit trail.
5. **UTC-only time model** — `timestamptz` storage, Hibernate pinned to UTC; timezone conversion out
   of scope.
6. **DTOs + records at the boundary**; entities are never serialized directly.

## 7. Concurrency strategy (summary)

- Transaction per use case (`@Transactional`).
- **Pessimistic write lock** on `flight_instance` → serializes all bookings for one flight.
- **Partial unique index** `(flight_instance_id, seat_label) WHERE status='BOOKED'` → hard DB-level
  guarantee; a violation is mapped to `409`, never `500`.
- First-booking instance creation race resolved by the `(schedule_id, flight_date)` unique
  constraint via `INSERT … ON CONFLICT DO NOTHING`.
- Verified by `BookingConcurrencyIntegrationTest` (12 threads, 1 winner) on real PostgreSQL.

## 8. Assumptions

See the [README](../README.md#assumptions). Key ones: single airline; preloaded airports & aircraft;
immutable schedules; fixed seat maps; 365-day UTC window; minimal passenger data; auth/payments out
of scope.

## 9. Scalability notes (beyond current scope)

- Service is **stateless** → scale horizontally behind a load balancer.
- Contention is localized to a single flight-instance row; different flights never block each other.
- Indexes support the hot paths: route lookup, `(schedule_id, flight_date)`, and seat-status counts.
- Natural next steps: read replicas for search, a materialized availability counter per instance to
  avoid counting seats, and partitioning `booking`/`booking_seat` by date.
