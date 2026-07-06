# ER Diagram

```mermaid
erDiagram
    AIRPORT ||--o{ FLIGHT_SCHEDULE : "source / destination"
    AIRCRAFT ||--o{ FLIGHT_SCHEDULE : "operates"
    FLIGHT_SCHEDULE ||--o{ SCHEDULE_DAY_OF_OPERATION : "runs on"
    FLIGHT_SCHEDULE ||--o{ FLIGHT_INSTANCE : "materializes"
    FLIGHT_INSTANCE ||--o{ BOOKING : "has"
    BOOKING ||--o{ BOOKING_SEAT : "holds"
    FLIGHT_INSTANCE ||--o{ BOOKING_SEAT : "assigns"

    AIRPORT {
        varchar code PK "IATA"
        varchar name
        varchar city
        varchar country
    }
    AIRCRAFT {
        bigint id PK
        varchar aircraft_type
        int seat_rows
        varchar seat_letters
    }
    FLIGHT_SCHEDULE {
        bigint id PK
        varchar flight_number UK
        varchar source_airport_code FK
        varchar destination_airport_code FK
        time departure_time
        time arrival_time
        int arrival_day_offset
        bigint aircraft_id FK
    }
    SCHEDULE_DAY_OF_OPERATION {
        bigint schedule_id FK
        varchar day_of_week
    }
    FLIGHT_INSTANCE {
        bigint id PK
        bigint schedule_id FK
        date flight_date
        varchar status
        timestamptz created_at
    }
    BOOKING {
        bigint id PK
        varchar pnr UK
        bigint flight_instance_id FK
        varchar status
        timestamptz created_at
        timestamptz cancelled_at
    }
    BOOKING_SEAT {
        bigint id PK
        bigint booking_id FK
        bigint flight_instance_id FK
        varchar seat_label
        varchar passenger_name
        varchar status
    }
```

**Uniqueness:** `flight_schedule.flight_number`; `flight_instance (schedule_id, flight_date)`;
`booking.pnr`; and the partial unique index `booking_seat (flight_instance_id, seat_label) WHERE status='BOOKED'`.
