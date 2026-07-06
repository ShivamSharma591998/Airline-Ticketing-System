# Sequence — Cancellation

```mermaid
sequenceDiagram
    autonumber
    participant C as Client
    participant BC as BookingController
    participant BS as BookingService (@Transactional)
    participant DB as PostgreSQL

    C->>BC: POST /api/bookings/{pnr}/cancel
    BC->>BS: cancel(pnr)
    BS->>DB: SELECT booking (+ seats) WHERE pnr = ?
    alt not found
        BS-->>BC: ResourceNotFoundException
        BC-->>C: 404 Not Found
    else already CANCELLED
        BS-->>BC: booking (unchanged)
        BC-->>C: 200 OK (idempotent)
    else CONFIRMED
        BS->>BS: booking.cancel() -> status=CANCELLED, seats=RELEASED
        BS->>DB: UPDATE booking + booking_seat rows
        Note over DB: seats leave the partial unique index -> immediately re-bookable
        BS-->>BC: booking
        BC-->>C: 200 OK {status: CANCELLED}
    end
```
