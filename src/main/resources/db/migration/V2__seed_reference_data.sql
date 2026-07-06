-- =====================================================================================
-- V2 — Seed reference & mock data: airports, aircraft, and a varied schedule network.
-- Bookings are intentionally NOT seeded here; create them through the API (they exercise
-- the real locking/booking path). See scripts/ for a one-command demo.
-- =====================================================================================

-- ---------------------------------------------------------------------------
-- Airports (IATA)
-- ---------------------------------------------------------------------------
INSERT INTO airport (code, name, city, country) VALUES
    ('DXB', 'Dubai International Airport',           'Dubai',         'United Arab Emirates'),
    ('LHR', 'London Heathrow Airport',               'London',        'United Kingdom'),
    ('JFK', 'John F. Kennedy International Airport',  'New York',      'United States'),
    ('SFO', 'San Francisco International Airport',    'San Francisco', 'United States'),
    ('SIN', 'Singapore Changi Airport',              'Singapore',     'Singapore'),
    ('BOM', 'Chhatrapati Shivaji Maharaj Intl',      'Mumbai',        'India'),
    ('DEL', 'Indira Gandhi International Airport',    'Delhi',         'India'),
    ('CDG', 'Paris Charles de Gaulle Airport',       'Paris',         'France'),
    ('FRA', 'Frankfurt Airport',                     'Frankfurt',     'Germany'),
    ('SYD', 'Sydney Kingsford Smith Airport',        'Sydney',        'Australia');

-- ---------------------------------------------------------------------------
-- Aircraft (seat map = rows x letters; fixed per aircraft)
-- ---------------------------------------------------------------------------
INSERT INTO aircraft (aircraft_type, seat_rows, seat_letters) VALUES
    ('Airbus A320-200',   30, 'ABCDEF'),      -- 180 seats (3-3)
    ('Boeing 737-800',    32, 'ABCDEF'),      -- 192 seats (3-3)
    ('Boeing 777-300ER',  40, 'ABCDEFGHJK'),  -- 400 seats (3-4-3, no I)
    ('Airbus A350-900',   35, 'ABCDEFGHJK');  -- 350 seats (3-4-3, no I)

-- ---------------------------------------------------------------------------
-- Flight schedules (templates). All times UTC. offset=1 => arrives next calendar day.
-- ---------------------------------------------------------------------------
INSERT INTO flight_schedule
    (flight_number, source_airport_code, destination_airport_code, departure_time, arrival_time, arrival_day_offset, aircraft_id)
VALUES
    ('XY101', 'DXB', 'LHR', '09:30', '13:45', 0, (SELECT id FROM aircraft WHERE aircraft_type = 'Airbus A320-200')),
    ('XY102', 'LHR', 'DXB', '15:30', '23:55', 0, (SELECT id FROM aircraft WHERE aircraft_type = 'Airbus A320-200')),
    ('XY201', 'DXB', 'JFK', '02:15', '08:30', 0, (SELECT id FROM aircraft WHERE aircraft_type = 'Boeing 777-300ER')),
    ('XY202', 'JFK', 'DXB', '11:00', '07:45', 1, (SELECT id FROM aircraft WHERE aircraft_type = 'Boeing 777-300ER')),
    ('XY305', 'DXB', 'SIN', '03:00', '14:20', 0, (SELECT id FROM aircraft WHERE aircraft_type = 'Airbus A350-900')),
    ('XY306', 'SIN', 'DXB', '22:00', '01:30', 1, (SELECT id FROM aircraft WHERE aircraft_type = 'Airbus A350-900')),
    ('XY410', 'DXB', 'BOM', '19:00', '23:45', 0, (SELECT id FROM aircraft WHERE aircraft_type = 'Boeing 737-800')),
    ('XY411', 'BOM', 'DXB', '04:30', '06:15', 0, (SELECT id FROM aircraft WHERE aircraft_type = 'Boeing 737-800')),
    ('XY520', 'DXB', 'DEL', '21:00', '01:30', 1, (SELECT id FROM aircraft WHERE aircraft_type = 'Boeing 737-800')),
    ('XY610', 'DXB', 'CDG', '08:00', '12:30', 0, (SELECT id FROM aircraft WHERE aircraft_type = 'Airbus A320-200')),
    ('XY700', 'DXB', 'SYD', '22:30', '18:00', 1, (SELECT id FROM aircraft WHERE aircraft_type = 'Boeing 777-300ER')),
    ('XY810', 'DXB', 'FRA', '09:00', '12:45', 0, (SELECT id FROM aircraft WHERE aircraft_type = 'Airbus A320-200'));

-- ---------------------------------------------------------------------------
-- Days of operation per schedule
-- ---------------------------------------------------------------------------
-- XY101 / XY102: Mon, Wed, Fri
INSERT INTO schedule_day_of_operation (schedule_id, day_of_week)
SELECT s.id, d.day FROM flight_schedule s
CROSS JOIN (VALUES ('MONDAY'),('WEDNESDAY'),('FRIDAY')) AS d(day)
WHERE s.flight_number IN ('XY101','XY102');

-- XY201 / XY202: Daily
INSERT INTO schedule_day_of_operation (schedule_id, day_of_week)
SELECT s.id, d.day FROM flight_schedule s
CROSS JOIN (VALUES ('MONDAY'),('TUESDAY'),('WEDNESDAY'),('THURSDAY'),('FRIDAY'),('SATURDAY'),('SUNDAY')) AS d(day)
WHERE s.flight_number IN ('XY201','XY202');

-- XY305 / XY306: Tue, Thu, Sat, Sun
INSERT INTO schedule_day_of_operation (schedule_id, day_of_week)
SELECT s.id, d.day FROM flight_schedule s
CROSS JOIN (VALUES ('TUESDAY'),('THURSDAY'),('SATURDAY'),('SUNDAY')) AS d(day)
WHERE s.flight_number IN ('XY305','XY306');

-- XY410 / XY411: Daily
INSERT INTO schedule_day_of_operation (schedule_id, day_of_week)
SELECT s.id, d.day FROM flight_schedule s
CROSS JOIN (VALUES ('MONDAY'),('TUESDAY'),('WEDNESDAY'),('THURSDAY'),('FRIDAY'),('SATURDAY'),('SUNDAY')) AS d(day)
WHERE s.flight_number IN ('XY410','XY411');

-- XY520: Mon-Fri
INSERT INTO schedule_day_of_operation (schedule_id, day_of_week)
SELECT s.id, d.day FROM flight_schedule s
CROSS JOIN (VALUES ('MONDAY'),('TUESDAY'),('WEDNESDAY'),('THURSDAY'),('FRIDAY')) AS d(day)
WHERE s.flight_number = 'XY520';

-- XY610: Daily
INSERT INTO schedule_day_of_operation (schedule_id, day_of_week)
SELECT s.id, d.day FROM flight_schedule s
CROSS JOIN (VALUES ('MONDAY'),('TUESDAY'),('WEDNESDAY'),('THURSDAY'),('FRIDAY'),('SATURDAY'),('SUNDAY')) AS d(day)
WHERE s.flight_number = 'XY610';

-- XY700: Wed, Sat
INSERT INTO schedule_day_of_operation (schedule_id, day_of_week)
SELECT s.id, d.day FROM flight_schedule s
CROSS JOIN (VALUES ('WEDNESDAY'),('SATURDAY')) AS d(day)
WHERE s.flight_number = 'XY700';

-- XY810: Mon, Thu, Sat
INSERT INTO schedule_day_of_operation (schedule_id, day_of_week)
SELECT s.id, d.day FROM flight_schedule s
CROSS JOIN (VALUES ('MONDAY'),('THURSDAY'),('SATURDAY')) AS d(day)
WHERE s.flight_number = 'XY810';
