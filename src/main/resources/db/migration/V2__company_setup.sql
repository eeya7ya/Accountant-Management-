-- Company setup wizard fields
ALTER TABLE tenants
    ADD COLUMN financial_year_start VARCHAR(5) NOT NULL DEFAULT '01-01',
    ADD COLUMN logo_path            TEXT,
    ADD COLUMN setup_completed      BOOLEAN NOT NULL DEFAULT FALSE;
