CREATE TABLE orders (
    id            BIGSERIAL      PRIMARY KEY,
    customer_name VARCHAR(100)   NOT NULL,
    status        VARCHAR(20)    NOT NULL CHECK (status IN ('PENDING', 'CONFIRMED', 'CANCELLED')),
    total_amount  NUMERIC(14, 2) NOT NULL CHECK (total_amount >= 0),
    created_at    TIMESTAMPTZ    NOT NULL,
    updated_at    TIMESTAMPTZ    NOT NULL,
    version       BIGINT         NOT NULL DEFAULT 0
);

CREATE TABLE order_items (
    id           BIGSERIAL      PRIMARY KEY,
    order_id     BIGINT         NOT NULL REFERENCES orders (id),
    product_id   BIGINT         NOT NULL,   -- FK jaan-boojh ke nahi (alag module)
    product_name VARCHAR(150)   NOT NULL,
    quantity     INTEGER        NOT NULL CHECK (quantity > 0),
    unit_price   NUMERIC(12, 2) NOT NULL CHECK (unit_price > 0),
    line_total   NUMERIC(14, 2) NOT NULL CHECK (line_total > 0)
);

CREATE INDEX idx_order_items_order_id ON order_items (order_id);
CREATE INDEX idx_orders_customer_name ON orders (LOWER(customer_name));