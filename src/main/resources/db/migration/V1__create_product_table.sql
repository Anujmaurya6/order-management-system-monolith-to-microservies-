CREATE TABLE products (
    id          BIGSERIAL PRIMARY KEY,
    name        VARCHAR(150)   NOT NULL,
    description VARCHAR(1000),
    price       NUMERIC(12, 2) NOT NULL CHECK (price > 0),
    active      BOOLEAN        NOT NULL DEFAULT TRUE,
    created_at  TIMESTAMPTZ    NOT NULL,
    updated_at  TIMESTAMPTZ    NOT NULL,
    version     BIGINT         NOT NULL DEFAULT 0
);

CREATE UNIQUE INDEX uk_products_name_lower ON products (LOWER(name));
CREATE INDEX idx_products_active ON products (active);