CREATE TABLE wallets (
    seller_id     UUID PRIMARY KEY,
    balance_paise BIGINT NOT NULL CHECK (balance_paise >= 0),
    version       BIGINT NOT NULL DEFAULT 0
);

CREATE TABLE shipments (
    id                  UUID PRIMARY KEY,
    seller_id           UUID NOT NULL,
    quote_id            UUID NOT NULL,
    courier_code        VARCHAR(20) NOT NULL,
    from_pin            VARCHAR(6) NOT NULL,
    to_pin              VARCHAR(6) NOT NULL,
    chargeable_grams    INTEGER NOT NULL,
    tracking_no         VARCHAR(40) UNIQUE,
    receiver_name       VARCHAR(100) NOT NULL,
    receiver_phone      VARCHAR(15) NOT NULL,
    receiver_email      VARCHAR(200) NOT NULL,
    receiver_address    VARCHAR(500) NOT NULL,
    price_paise         BIGINT NOT NULL,
    status              VARCHAR(20) NOT NULL,
    idempotency_key     VARCHAR(80) NOT NULL,
    tracking_registered BOOLEAN NOT NULL DEFAULT FALSE,
    booking_attempts    INTEGER NOT NULL DEFAULT 0,
    created_at          TIMESTAMPTZ NOT NULL DEFAULT now(),
    UNIQUE (seller_id, idempotency_key)
);
CREATE INDEX idx_shipments_seller_created ON shipments (seller_id, created_at);

CREATE TABLE wallet_ledger (
    id           UUID PRIMARY KEY,
    seller_id    UUID NOT NULL,
    shipment_id  UUID REFERENCES shipments,
    type         VARCHAR(10) NOT NULL CHECK (type IN ('TOPUP', 'DEBIT', 'REFUND')),
    amount_paise BIGINT NOT NULL,          -- DEBIT rows are negative
    note         VARCHAR(200),
    created_at   TIMESTAMPTZ NOT NULL DEFAULT now()
);
-- one debit and at most one refund per shipment
CREATE UNIQUE INDEX idx_ledger_once ON wallet_ledger (shipment_id, type) WHERE shipment_id IS NOT NULL;

CREATE TABLE bulk_jobs (
    id        UUID PRIMARY KEY,
    seller_id UUID NOT NULL,
    total     INTEGER NOT NULL,
    booked    INTEGER NOT NULL DEFAULT 0,
    failed    INTEGER NOT NULL DEFAULT 0,
    status    VARCHAR(10) NOT NULL
);

CREATE TABLE bulk_job_rows (
    id          UUID PRIMARY KEY,
    job_id      UUID NOT NULL REFERENCES bulk_jobs,
    row_no      INTEGER NOT NULL,
    data        TEXT NOT NULL,
    status      VARCHAR(12) NOT NULL,
    shipment_id UUID,
    error       VARCHAR(300),
    next_try_at TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX idx_rows_pending ON bulk_job_rows (status, next_try_at);
