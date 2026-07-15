-- =====================================================================================
-- V3 — Seed a couple of DEMO bookings so the read endpoints return data out of the box.
--
-- NOTE: Real bookings should be
-- through the API (POST /api/bookings), which
-- exercises the pessimistic-lock / conflict path. These rows exist purely so that
-- GET /api/bookings/{pnr} has something to return in Swagger without booking first.
-- Fixed, memorable PNRs:
--   DEMO24  -> CONFIRMED, seats 12A / 12B
--   DEMO25  -> CANCELLED, seat 14C (released)
-- Both hang off flight XY201 (DXB -> JFK, daily) on CURRENT_DATE + 7.
-- =====================================================================================

-- Materialize a flight instance for XY201 seven days out (idempotent against the unique key).
INSERT INTO flight_instance (schedule_id, flight_date, status)
SELECT s.id, CURRENT_DATE + 7, 'SCHEDULED'
FROM flight_schedule s
WHERE s.flight_number = 'XY201'
ON CONFLICT (schedule_id, flight_date) DO NOTHING;

-- ---------------------------------------------------------------------------
-- DEMO24 — a confirmed 2-passenger booking
-- ---------------------------------------------------------------------------
INSERT INTO booking (pnr, flight_instance_id, status)
SELECT 'DEMO24', fi.id, 'CONFIRMED'
FROM flight_instance fi
JOIN flight_schedule s ON s.id = fi.schedule_id
WHERE s.flight_number = 'XY201' AND fi.flight_date = CURRENT_DATE + 7;

INSERT INTO booking_seat (booking_id, flight_instance_id, seat_label, passenger_name, status)
SELECT b.id, b.flight_instance_id, v.seat_label, v.passenger_name, 'BOOKED'
FROM booking b
CROSS JOIN (VALUES
    ('12A', 'Alice Traveler'),
    ('12B', 'Bob Traveler')
) AS v(seat_label, passenger_name)
WHERE b.pnr = 'DEMO24';

-- ---------------------------------------------------------------------------
-- DEMO25 — a cancelled booking (seat released, so it shows the CANCELLED shape)
-- ---------------------------------------------------------------------------
INSERT INTO booking (pnr, flight_instance_id, status, cancelled_at)
SELECT 'DEMO25', fi.id, 'CANCELLED', now()
FROM flight_instance fi
JOIN flight_schedule s ON s.id = fi.schedule_id
WHERE s.flight_number = 'XY201' AND fi.flight_date = CURRENT_DATE + 7;

INSERT INTO booking_seat (booking_id, flight_instance_id, seat_label, passenger_name, status)
SELECT b.id, b.flight_instance_id, '14C', 'Carol Cancelled', 'RELEASED'
FROM booking b
WHERE b.pnr = 'DEMO25';
