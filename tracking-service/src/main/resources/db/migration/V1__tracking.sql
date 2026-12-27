CREATE TABLE tracked_shipments (
    shipment_id    UUID PRIMARY KEY,
    tracking_no    VARCHAR(40) NOT NULL UNIQUE,
    courier_code   VARCHAR(20) NOT NULL,
    receiver_email VARCHAR(200) NOT NULL,
    status         VARCHAR(20) NOT NULL,
    next_check_at  TIMESTAMPTZ
);
CREATE INDEX idx_tracked_next ON tracked_shipments (next_check_at);

CREATE TABLE tracking_events (
    id          UUID PRIMARY KEY,
    shipment_id UUID NOT NULL REFERENCES tracked_shipments,
    status      VARCHAR(20) NOT NULL,
    city        VARCHAR(100) NOT NULL,
    event_time  TIMESTAMPTZ NOT NULL,
    synced      BOOLEAN NOT NULL DEFAULT FALSE,
    UNIQUE (shipment_id, status, event_time)
);
