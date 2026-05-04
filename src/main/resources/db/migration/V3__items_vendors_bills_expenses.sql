-- =============================================================
-- Items, Vendors, Bills, Expenses
-- Powers Items/Purchases/Reports modules + dashboard cards
-- =============================================================

-- ---- Items (products / services catalog) ----
CREATE TABLE items (
    id              BIGSERIAL PRIMARY KEY,
    tenant_id       BIGINT NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    sku             VARCHAR(80),
    name            VARCHAR(200) NOT NULL,
    description     TEXT,
    type            VARCHAR(20) NOT NULL DEFAULT 'GOODS' CHECK (type IN ('GOODS','SERVICE')),
    unit            VARCHAR(20),
    sale_price      NUMERIC(20,3) NOT NULL DEFAULT 0,
    purchase_price  NUMERIC(20,3) NOT NULL DEFAULT 0,
    tax_percent     NUMERIC(5,2)  NOT NULL DEFAULT 16.00,
    active          BOOLEAN NOT NULL DEFAULT TRUE,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    UNIQUE (tenant_id, sku)
);
CREATE INDEX idx_items_tenant ON items(tenant_id);

-- ---- Vendors (suppliers) ----
CREATE TABLE vendors (
    id              BIGSERIAL PRIMARY KEY,
    tenant_id       BIGINT NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    code            VARCHAR(40) NOT NULL,
    name            VARCHAR(200) NOT NULL,
    trn             VARCHAR(50),
    contact_name    VARCHAR(200),
    email           VARCHAR(200),
    phone           VARCHAR(50),
    address         TEXT,
    city            VARCHAR(100),
    notes           TEXT,
    opening_balance NUMERIC(20,3) NOT NULL DEFAULT 0,
    active          BOOLEAN NOT NULL DEFAULT TRUE,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    UNIQUE (tenant_id, code)
);
CREATE INDEX idx_vendors_tenant ON vendors(tenant_id);

-- ---- Bills (vendor invoices we owe) ----
CREATE TABLE bills (
    id                  BIGSERIAL PRIMARY KEY,
    tenant_id           BIGINT NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    vendor_id           BIGINT NOT NULL REFERENCES vendors(id),
    number              VARCHAR(60) NOT NULL,
    issue_date          DATE NOT NULL,
    due_date            DATE,
    currency            VARCHAR(3) NOT NULL DEFAULT 'JOD',
    subtotal            NUMERIC(20,3) NOT NULL DEFAULT 0,
    tax_percent         NUMERIC(5,2)  NOT NULL DEFAULT 16.00,
    tax_amount          NUMERIC(20,3) NOT NULL DEFAULT 0,
    total               NUMERIC(20,3) NOT NULL DEFAULT 0,
    paid_amount         NUMERIC(20,3) NOT NULL DEFAULT 0,
    status              VARCHAR(20) NOT NULL CHECK (status IN ('DRAFT','OPEN','PARTIAL','PAID','VOID','OVERDUE')),
    notes               TEXT,
    created_by          BIGINT REFERENCES users(id),
    created_at          TIMESTAMPTZ NOT NULL DEFAULT now(),
    UNIQUE (tenant_id, number)
);
CREATE INDEX idx_bills_tenant_vendor ON bills(tenant_id, vendor_id);
CREATE INDEX idx_bills_status ON bills(status);

CREATE TABLE bill_lines (
    id              BIGSERIAL PRIMARY KEY,
    bill_id         BIGINT NOT NULL REFERENCES bills(id) ON DELETE CASCADE,
    line_no         INT NOT NULL,
    description     VARCHAR(500) NOT NULL,
    quantity        NUMERIC(20,3) NOT NULL,
    unit_price      NUMERIC(20,3) NOT NULL,
    line_total      NUMERIC(20,3) NOT NULL,
    UNIQUE (bill_id, line_no)
);

-- ---- Expense categories + expenses ----
CREATE TABLE expense_categories (
    id              BIGSERIAL PRIMARY KEY,
    tenant_id       BIGINT NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    name            VARCHAR(120) NOT NULL,
    active          BOOLEAN NOT NULL DEFAULT TRUE,
    UNIQUE (tenant_id, name)
);

CREATE TABLE expenses (
    id              BIGSERIAL PRIMARY KEY,
    tenant_id       BIGINT NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    category_id     BIGINT REFERENCES expense_categories(id),
    vendor_id       BIGINT REFERENCES vendors(id),
    spent_at        DATE NOT NULL,
    amount          NUMERIC(20,3) NOT NULL,
    currency        VARCHAR(3) NOT NULL DEFAULT 'JOD',
    description     VARCHAR(500),
    payment_method  VARCHAR(20) NOT NULL DEFAULT 'CASH'
                    CHECK (payment_method IN ('CASH','CARD','BANK_TRANSFER','CHEQUE','OTHER')),
    reference       VARCHAR(120),
    created_by      BIGINT REFERENCES users(id),
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX idx_expenses_tenant_date ON expenses(tenant_id, spent_at);

-- ---- Seed a few categories for the default tenant ----
INSERT INTO expense_categories(tenant_id, name) VALUES
  (1, 'Rent'),
  (1, 'Utilities'),
  (1, 'Salaries'),
  (1, 'Office Supplies'),
  (1, 'Travel'),
  (1, 'Marketing'),
  (1, 'Other');
