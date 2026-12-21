CREATE TABLE inventory (
    product_id         BIGINT      PRIMARY KEY,
    available_quantity INTEGER     NOT NULL DEFAULT 0 CHECK (available_quantity >= 0),
    created_at         TIMESTAMPTZ NOT NULL,
    updated_at         TIMESTAMPTZ NOT NULL,
    version            BIGINT      NOT NULL DEFAULT 0
);