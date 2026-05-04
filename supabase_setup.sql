-- Run this in the Supabase SQL Editor to set up your tables

CREATE TABLE IF NOT EXISTS users (
    id            SERIAL PRIMARY KEY,
    username      TEXT    UNIQUE NOT NULL,
    email         TEXT    UNIQUE NOT NULL,
    password_hash TEXT    NOT NULL,
    full_name     TEXT,
    phone         TEXT,
    created_at    TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS buses (
    id              SERIAL PRIMARY KEY,
    bus_name        TEXT    NOT NULL,
    bus_number      TEXT    NOT NULL,
    bus_type        TEXT    NOT NULL,
    operator        TEXT    NOT NULL,
    from_city       TEXT    NOT NULL,
    to_city         TEXT    NOT NULL,
    departure_time  TEXT    NOT NULL,
    arrival_time    TEXT    NOT NULL,
    duration        TEXT    NOT NULL,
    price           NUMERIC   NOT NULL,
    total_seats     INTEGER NOT NULL,
    rating          NUMERIC   DEFAULT 4.0,
    amenities       TEXT,
    bus_image       TEXT
);

CREATE TABLE IF NOT EXISTS bookings (
    id               SERIAL PRIMARY KEY,
    booking_id       TEXT    UNIQUE NOT NULL,
    user_id          INTEGER NOT NULL REFERENCES users(id),
    bus_id           INTEGER NOT NULL REFERENCES buses(id),
    travel_date      TEXT    NOT NULL,
    total_passengers INTEGER NOT NULL,
    total_amount     NUMERIC   NOT NULL,
    status           TEXT   DEFAULT 'confirmed',
    created_at       TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS passengers (
    id          SERIAL PRIMARY KEY,
    booking_id  TEXT    NOT NULL REFERENCES bookings(booking_id),
    name        TEXT    NOT NULL,
    age         INTEGER NOT NULL,
    gender      TEXT    NOT NULL,
    seat_number TEXT    NOT NULL
);

CREATE TABLE IF NOT EXISTS booked_seats (
    id          SERIAL PRIMARY KEY,
    bus_id      INTEGER NOT NULL REFERENCES buses(id),
    travel_date TEXT    NOT NULL,
    seat_number TEXT    NOT NULL,
    booking_id  TEXT    NOT NULL REFERENCES bookings(booking_id)
);

CREATE TABLE IF NOT EXISTS payments (
    id              SERIAL PRIMARY KEY,
    booking_id      TEXT    NOT NULL REFERENCES bookings(booking_id),
    amount          NUMERIC   NOT NULL,
    payment_method  TEXT    NOT NULL,
    transaction_id  TEXT    UNIQUE NOT NULL,
    status          TEXT   DEFAULT 'success',
    created_at      TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- Seed Initial Data
INSERT INTO buses (bus_name, bus_number, bus_type, operator, from_city, to_city, departure_time, arrival_time, duration, price, total_seats, rating, amenities) VALUES
('RouteRush Express', 'RR-1001', 'AC Sleeper', 'RouteRush Premium', 'Chennai', 'Madurai', '21:00', '05:30', '8h 30m', 899, 36, 4.6, 'WiFi,Charging,Blanket,Water Bottle'),
('RouteRush Economy', 'RE-1002', 'Non-AC Seater', 'RouteRush', 'Chennai', 'Madurai', '14:00', '22:00', '8h 00m', 499, 50, 4.0, 'Charging,Water Bottle'),
('SRS Travels Deluxe', 'SR-1003', 'Volvo Multi-Axle', 'SRS Travels', 'Chennai', 'Madurai', '22:30', '06:30', '8h 00m', 999, 45, 4.5, 'WiFi,AC,Blanket,Snacks'),
('Parveen Travels', 'PV-1004', 'AC Seater', 'Parveen Travels', 'Madurai', 'Chennai', '20:00', '04:30', '8h 30m', 749, 45, 4.2, 'AC,Charging,Water Bottle'),
('Omni Bus Luxury', 'OB-2001', 'AC Sleeper', 'Omni Bus', 'Chennai', 'Coimbatore', '22:00', '05:30', '7h 30m', 849, 36, 4.3, 'WiFi,Blanket,Charging,Water Bottle'),
('KPN Super Deluxe', 'KP-2002', 'Volvo Multi-Axle', 'KPN Travels', 'Chennai', 'Coimbatore', '21:00', '05:00', '8h 00m', 949, 45, 4.5, 'WiFi,AC,TV,Blanket,Snacks'),
('RouteRush Trichy', 'RR-3001', 'AC Sleeper', 'RouteRush Premium', 'Chennai', 'Trichy', '22:30', '05:00', '6h 30m', 749, 36, 4.4, 'WiFi,Blanket,Charging'),
('RouteRush Salem', 'RR-4002', 'AC Seater', 'RouteRush', 'Chennai', 'Salem', '15:00', '21:30', '6h 30m', 549, 45, 4.1, 'AC,Charging,Water Bottle'),
('KPN Nellai Express', 'KP-5001', 'AC Sleeper', 'KPN Travels', 'Chennai', 'Tirunelveli', '18:00', '06:00', '12h 00m', 1099, 36, 4.4, 'WiFi,Blanket,Dinner,Charging'),
('RouteRush BLR', 'RR-2101', 'AC Sleeper', 'RouteRush Premium', 'Chennai', 'Bangalore', '22:00', '06:00', '8h 00m', 899, 36, 4.5, 'WiFi,Charging,Blanket,Water Bottle');
