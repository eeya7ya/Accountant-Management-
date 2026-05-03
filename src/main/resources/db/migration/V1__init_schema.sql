-- =============================================================
-- Accounting Management System - Initial Schema
-- Multi-tenant, JOD-precise (NUMERIC(20,3)), Jordan tax-aware
-- =============================================================

CREATE EXTENSION IF NOT EXISTS pgcrypto;

-- ---- Tenants (accounting firms) ----
CREATE TABLE tenants (
    id              BIGSERIAL PRIMARY KEY,
    name            VARCHAR(200) NOT NULL,
    trn             VARCHAR(50),
    country         VARCHAR(2)  NOT NULL DEFAULT 'JO',
    currency        VARCHAR(3)  NOT NULL DEFAULT 'JOD',
    locale          VARCHAR(8)  NOT NULL DEFAULT 'en',
    gst_percent     NUMERIC(5,2) NOT NULL DEFAULT 16.00,
    address         TEXT,
    phone           VARCHAR(50),
    email           VARCHAR(200),
    active          BOOLEAN NOT NULL DEFAULT TRUE,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now()
);

-- ---- Users ----
CREATE TABLE users (
    id              BIGSERIAL PRIMARY KEY,
    tenant_id       BIGINT NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    username        VARCHAR(100) NOT NULL,
    password_hash   VARCHAR(255) NOT NULL,
    full_name       VARCHAR(200) NOT NULL,
    email           VARCHAR(200),
    role            VARCHAR(20)  NOT NULL CHECK (role IN ('ADMIN','ACCOUNTANT','VIEWER')),
    active          BOOLEAN NOT NULL DEFAULT TRUE,
    last_login_at   TIMESTAMPTZ,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    UNIQUE (tenant_id, username)
);

CREATE TABLE login_audit (
    id              BIGSERIAL PRIMARY KEY,
    user_id         BIGINT REFERENCES users(id) ON DELETE SET NULL,
    username        VARCHAR(100) NOT NULL,
    success         BOOLEAN NOT NULL,
    ip              VARCHAR(64),
    at              TIMESTAMPTZ NOT NULL DEFAULT now()
);

-- ---- Clients ----
CREATE TABLE clients (
    id              BIGSERIAL PRIMARY KEY,
    tenant_id       BIGINT NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    code            VARCHAR(40) NOT NULL,
    name            VARCHAR(200) NOT NULL,
    name_ar         VARCHAR(200),
    trn             VARCHAR(50),
    contact_name    VARCHAR(200),
    email           VARCHAR(200),
    phone           VARCHAR(50),
    address         TEXT,
    city            VARCHAR(100),
    notes           TEXT,
    folder_path     TEXT,
    opening_balance NUMERIC(20,3) NOT NULL DEFAULT 0,
    active          BOOLEAN NOT NULL DEFAULT TRUE,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    UNIQUE (tenant_id, code)
);

CREATE TABLE client_documents (
    id              BIGSERIAL PRIMARY KEY,
    client_id       BIGINT NOT NULL REFERENCES clients(id) ON DELETE CASCADE,
    file_name       VARCHAR(255) NOT NULL,
    file_path       TEXT NOT NULL,
    mime_type       VARCHAR(100),
    size_bytes      BIGINT,
    uploaded_by     BIGINT REFERENCES users(id),
    uploaded_at     TIMESTAMPTZ NOT NULL DEFAULT now()
);

-- ---- Chart of accounts (basic double-entry support) ----
CREATE TABLE accounts (
    id              BIGSERIAL PRIMARY KEY,
    tenant_id       BIGINT NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    code            VARCHAR(20) NOT NULL,
    name            VARCHAR(200) NOT NULL,
    type            VARCHAR(20) NOT NULL CHECK (type IN ('ASSET','LIABILITY','EQUITY','REVENUE','EXPENSE')),
    parent_id       BIGINT REFERENCES accounts(id),
    active          BOOLEAN NOT NULL DEFAULT TRUE,
    UNIQUE (tenant_id, code)
);

-- ---- Invoices ----
CREATE TABLE invoices (
    id                  BIGSERIAL PRIMARY KEY,
    tenant_id           BIGINT NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    client_id           BIGINT NOT NULL REFERENCES clients(id),
    number              VARCHAR(40) NOT NULL,
    issue_date          DATE NOT NULL,
    due_date            DATE,
    currency            VARCHAR(3) NOT NULL DEFAULT 'JOD',
    subtotal            NUMERIC(20,3) NOT NULL DEFAULT 0,
    discount_amount     NUMERIC(20,3) NOT NULL DEFAULT 0,
    tax_percent         NUMERIC(5,2)  NOT NULL DEFAULT 16.00,
    tax_amount          NUMERIC(20,3) NOT NULL DEFAULT 0,
    total               NUMERIC(20,3) NOT NULL DEFAULT 0,
    paid_amount         NUMERIC(20,3) NOT NULL DEFAULT 0,
    status              VARCHAR(20) NOT NULL CHECK (status IN ('DRAFT','ISSUED','PARTIAL','PAID','VOID','OVERDUE')),
    notes               TEXT,
    created_by          BIGINT REFERENCES users(id),
    created_at          TIMESTAMPTZ NOT NULL DEFAULT now(),
    UNIQUE (tenant_id, number)
);

CREATE TABLE invoice_lines (
    id              BIGSERIAL PRIMARY KEY,
    invoice_id      BIGINT NOT NULL REFERENCES invoices(id) ON DELETE CASCADE,
    line_no         INT NOT NULL,
    description     VARCHAR(500) NOT NULL,
    quantity        NUMERIC(20,3) NOT NULL,
    unit_price      NUMERIC(20,3) NOT NULL,
    line_total      NUMERIC(20,3) NOT NULL,
    UNIQUE (invoice_id, line_no)
);

-- ---- Payments ----
CREATE TABLE payments (
    id                  BIGSERIAL PRIMARY KEY,
    tenant_id           BIGINT NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    client_id           BIGINT NOT NULL REFERENCES clients(id),
    invoice_id          BIGINT REFERENCES invoices(id),
    paid_at             TIMESTAMPTZ NOT NULL,
    amount              NUMERIC(20,3) NOT NULL,
    currency            VARCHAR(3) NOT NULL DEFAULT 'JOD',
    method              VARCHAR(20) NOT NULL CHECK (method IN ('CASH','CARD','BANK_TRANSFER','CHEQUE','OTHER')),
    reference           VARCHAR(100),
    gateway             VARCHAR(40),
    gateway_txn_id      VARCHAR(120),
    status              VARCHAR(20) NOT NULL CHECK (status IN ('PENDING','SUCCEEDED','FAILED','REFUNDED')),
    notes               TEXT,
    created_by          BIGINT REFERENCES users(id),
    created_at          TIMESTAMPTZ NOT NULL DEFAULT now()
);

-- ---- POS transactions (raw + normalized) ----
CREATE TABLE pos_sources (
    id              BIGSERIAL PRIMARY KEY,
    tenant_id       BIGINT NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    name            VARCHAR(120) NOT NULL,
    kind            VARCHAR(20) NOT NULL CHECK (kind IN ('CSV','API','SERIAL','MANUAL')),
    config_json     JSONB,
    active          BOOLEAN NOT NULL DEFAULT TRUE
);

CREATE TABLE pos_transactions (
    id              BIGSERIAL PRIMARY KEY,
    tenant_id       BIGINT NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    source_id       BIGINT REFERENCES pos_sources(id),
    external_id     VARCHAR(120),
    occurred_at     TIMESTAMPTZ NOT NULL,
    terminal        VARCHAR(60),
    cashier         VARCHAR(120),
    item_count      INT,
    subtotal        NUMERIC(20,3) NOT NULL,
    tax_amount      NUMERIC(20,3) NOT NULL DEFAULT 0,
    total           NUMERIC(20,3) NOT NULL,
    payment_method  VARCHAR(30),
    raw_payload     JSONB,
    imported_at     TIMESTAMPTZ NOT NULL DEFAULT now(),
    UNIQUE (tenant_id, source_id, external_id)
);

CREATE TABLE pos_transaction_items (
    id              BIGSERIAL PRIMARY KEY,
    pos_tx_id       BIGINT NOT NULL REFERENCES pos_transactions(id) ON DELETE CASCADE,
    line_no         INT NOT NULL,
    sku             VARCHAR(80),
    description     VARCHAR(255),
    quantity        NUMERIC(20,3) NOT NULL,
    unit_price      NUMERIC(20,3) NOT NULL,
    line_total      NUMERIC(20,3) NOT NULL
);

-- ---- Indexes ----
CREATE INDEX idx_clients_tenant         ON clients(tenant_id);
CREATE INDEX idx_invoices_tenant_client ON invoices(tenant_id, client_id);
CREATE INDEX idx_invoices_status        ON invoices(status);
CREATE INDEX idx_payments_tenant_client ON payments(tenant_id, client_id);
CREATE INDEX idx_pos_tx_tenant_time     ON pos_transactions(tenant_id, occurred_at);

-- ---- Seed default tenant + admin (password: admin123) ----
INSERT INTO tenants (name, country, currency, locale, gst_percent)
VALUES ('Default Firm', 'JO', 'JOD', 'en', 16.00);

INSERT INTO users (tenant_id, username, password_hash, full_name, role)
VALUES (
  1,
  'admin',
  '$2a$10$G8trt3QFM/mTvEGpKn8Z0uk7pF61ToTbtM7BKmMzj7BVSGYYsjfBm',
  'System Administrator',
  'ADMIN'
);
