CREATE EXTENSION IF NOT EXISTS btree_gist;

CREATE TABLE services (
    id UUID PRIMARY KEY,
    name VARCHAR(100) NOT NULL UNIQUE,
    duration_minutes INTEGER NOT NULL CHECK (duration_minutes > 0),
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL
);

CREATE TABLE business_hours (
    day_of_week SMALLINT PRIMARY KEY CHECK (day_of_week BETWEEN 1 AND 7),
    closed BOOLEAN NOT NULL,
    opens_at TIME,
    closes_at TIME,
    CONSTRAINT business_hours_consistent CHECK (
        (closed = TRUE AND opens_at IS NULL AND closes_at IS NULL)
        OR (closed = FALSE AND opens_at IS NOT NULL AND closes_at IS NOT NULL AND opens_at < closes_at)
    )
);

CREATE TABLE bookings (
    id UUID PRIMARY KEY,
    service_id UUID NOT NULL REFERENCES services(id),
    customer_name VARCHAR(100) NOT NULL,
    customer_contact VARCHAR(150),
    starts_at TIMESTAMPTZ NOT NULL,
    ends_at TIMESTAMPTZ NOT NULL,
    status VARCHAR(20) NOT NULL CHECK (status IN ('CONFIRMED', 'CANCELLED', 'COMPLETED', 'NO_SHOW')),
    version BIGINT NOT NULL DEFAULT 0,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT bookings_valid_range CHECK (starts_at < ends_at)
);

CREATE INDEX bookings_date_status_idx ON bookings (starts_at, status);
CREATE INDEX bookings_customer_name_idx ON bookings (LOWER(customer_name));

ALTER TABLE bookings
    ADD CONSTRAINT bookings_no_confirmed_overlap
    EXCLUDE USING gist (
        service_id WITH =,
        tstzrange(starts_at, ends_at, '[)') WITH &&
    ) WHERE (status = 'CONFIRMED');

CREATE TABLE booking_audit (
    id UUID PRIMARY KEY,
    booking_id UUID NOT NULL REFERENCES bookings(id),
    action VARCHAR(40) NOT NULL,
    from_status VARCHAR(20),
    to_status VARCHAR(20),
    previous_starts_at TIMESTAMPTZ,
    new_starts_at TIMESTAMPTZ,
    actor VARCHAR(80) NOT NULL,
    reason VARCHAR(255),
    occurred_at TIMESTAMPTZ NOT NULL
);

CREATE INDEX booking_audit_booking_time_idx ON booking_audit (booking_id, occurred_at);

CREATE TABLE idempotency_keys (
    key VARCHAR(120) PRIMARY KEY,
    request_hash CHAR(64) NOT NULL,
    response_status INTEGER NOT NULL,
    response_body JSONB NOT NULL,
    created_at TIMESTAMPTZ NOT NULL,
    expires_at TIMESTAMPTZ NOT NULL
);
