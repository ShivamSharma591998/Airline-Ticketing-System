# Tests

This project follows the **standard Maven layout**, so the executable test sources live under
[`src/test/java`](../src/test/java) (not this folder) — that is where the Maven Surefire/Failsafe
plugins discover them. This `tests/` directory exists to match the requested repository structure
and to document the testing approach.

## What is covered

| Test | Type | What it proves |
|------|------|----------------|
| `unit/SeatMapCalculatorTest` | Unit (no Spring) | Seat labels are generated in row-major order; capacity math; label validation. |
| `unit/BookingWindowTest` | Unit (fixed `Clock`) | The 0–365 day booking window boundaries are enforced deterministically. |
| `unit/FlightScheduleTest` | Unit | `operatesOn(date)` matches only the schedule's days of operation. |
| `integration/BookingFlowIntegrationTest` | Integration (Testcontainers) | Full HTTP lifecycle: search → seat map → book → look up → cancel → re-book; 409 on already-held seat; search excludes non-operating days. |
| `integration/BookingConcurrencyIntegrationTest` | Integration (Testcontainers) | **12 threads race for one seat → exactly one 201, eleven 409.** Distinct seats never conflict. |

## Running

```bash
# Unit tests only (no Docker needed)
mvn -Dtest='*Test' -DfailIfNoTests=false test

# Full suite incl. integration tests (requires a running Docker daemon for Testcontainers)
mvn verify
```

The integration tests start a real PostgreSQL 16 container so that pessimistic row locking
(`SELECT … FOR UPDATE`) and the partial unique index behave exactly as in production — an
in-memory database would not reproduce the concurrency semantics faithfully.
