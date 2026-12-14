-- Version 2.0 billing schema.
-- Safe to run against an existing PostgreSQL database before deploying the V2 backend.
BEGIN;

CREATE TABLE IF NOT EXISTS registered_vehicles (
    id BIGSERIAL PRIMARY KEY,
    apartment_id BIGINT NOT NULL REFERENCES apartments(id),
    vehicle_type VARCHAR(20) NOT NULL,
    plate_number VARCHAR(20) NOT NULL,
    valid_from DATE NOT NULL,
    valid_to DATE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_registered_vehicles_apartment_period
    ON registered_vehicles (apartment_id, valid_from, valid_to);
CREATE INDEX IF NOT EXISTS idx_registered_vehicles_plate
    ON registered_vehicles (plate_number);
CREATE UNIQUE INDEX IF NOT EXISTS uk_registered_vehicle_active_plate
    ON registered_vehicles (UPPER(plate_number))
    WHERE valid_to IS NULL;

CREATE TABLE IF NOT EXISTS utility_charges (
    id BIGSERIAL PRIMARY KEY,
    apartment_id BIGINT NOT NULL REFERENCES apartments(id),
    billing_year INTEGER NOT NULL,
    billing_month INTEGER NOT NULL,
    electricity_amount NUMERIC(14, 2) NOT NULL DEFAULT 0,
    water_amount NUMERIC(14, 2) NOT NULL DEFAULT 0,
    internet_amount NUMERIC(14, 2) NOT NULL DEFAULT 0,
    provider_reference VARCHAR(200),
    recorded_by_user_id BIGINT,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_utility_charges_apartment_period
        UNIQUE (apartment_id, billing_year, billing_month),
    CONSTRAINT ck_utility_charges_month CHECK (billing_month BETWEEN 1 AND 12),
    CONSTRAINT ck_utility_charges_nonnegative CHECK (
        electricity_amount >= 0 AND water_amount >= 0 AND internet_amount >= 0
    )
);

CREATE INDEX IF NOT EXISTS idx_utility_charges_period
    ON utility_charges (billing_year, billing_month);

ALTER TABLE invoices
    ADD COLUMN IF NOT EXISTS billed_to_person_id BIGINT,
    ADD COLUMN IF NOT EXISTS billed_to_name_snapshot VARCHAR(100),
    ADD COLUMN IF NOT EXISTS adjustment_sequence INTEGER NOT NULL DEFAULT 0,
    ADD COLUMN IF NOT EXISTS adjustment_of_invoice_id BIGINT;

ALTER TABLE invoices
    DROP CONSTRAINT IF EXISTS uk_invoices_apartment_period;

DO $$
BEGIN
    IF NOT EXISTS (
        SELECT 1 FROM pg_constraint
        WHERE conname = 'uk_invoices_apartment_period_adjustment'
          AND conrelid = 'invoices'::regclass
    ) THEN
        ALTER TABLE invoices
            ADD CONSTRAINT uk_invoices_apartment_period_adjustment
            UNIQUE (apartment_id, billing_year, billing_month, adjustment_sequence);
    END IF;
END
$$;

CREATE INDEX IF NOT EXISTS idx_invoices_adjustment_of
    ON invoices (adjustment_of_invoice_id);

ALTER TABLE invoice_lines
    ALTER COLUMN fee_rate_id DROP NOT NULL,
    ALTER COLUMN area_snapshot DROP NOT NULL;

ALTER TABLE invoice_lines
    ADD COLUMN IF NOT EXISTS quantity_snapshot NUMERIC(14, 2),
    ADD COLUMN IF NOT EXISTS unit_label_snapshot VARCHAR(30),
    ADD COLUMN IF NOT EXISTS description_snapshot VARCHAR(200),
    ADD COLUMN IF NOT EXISTS source_reference_snapshot VARCHAR(100);

COMMIT;
