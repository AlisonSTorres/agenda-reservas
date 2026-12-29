ALTER TABLE business_hours
    ALTER COLUMN day_of_week TYPE INTEGER
    USING day_of_week::INTEGER;

ALTER TABLE idempotency_keys
    ALTER COLUMN request_hash TYPE VARCHAR(64)
    USING request_hash::VARCHAR(64);
