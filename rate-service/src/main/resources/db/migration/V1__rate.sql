CREATE TABLE couriers (
    code    VARCHAR(20) PRIMARY KEY,
    name    VARCHAR(50) NOT NULL,
    enabled BOOLEAN NOT NULL DEFAULT TRUE
);
INSERT INTO couriers (code, name) VALUES
    ('ALPHA', 'Alpha Courier'), ('BRAVO', 'Bravo Courier'), ('CHARLIE', 'Charlie Courier');

CREATE TABLE quotes (
    id               UUID PRIMARY KEY,
    seller_id        UUID NOT NULL,
    courier_code     VARCHAR(20) NOT NULL REFERENCES couriers,
    from_pin         VARCHAR(6) NOT NULL,
    to_pin           VARCHAR(6) NOT NULL,
    chargeable_grams INTEGER NOT NULL,
    price_paise      BIGINT NOT NULL,
    delivery_days    INTEGER NOT NULL,
    expires_at       TIMESTAMPTZ NOT NULL
);

CREATE TABLE pincodes (
    pin        VARCHAR(6) PRIMARY KEY,
    city       VARCHAR(100) NOT NULL,
    state      VARCHAR(100) NOT NULL,
    fetched_at TIMESTAMPTZ NOT NULL
);
