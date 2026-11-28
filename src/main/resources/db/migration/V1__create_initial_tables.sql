CREATE TABLE users (
    id UUID PRIMARY KEY,
    name VARCHAR(120) NOT NULL,
    email VARCHAR(150) NOT NULL UNIQUE,
    password VARCHAR(255) NOT NULL,
    role VARCHAR(20) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL
);

CREATE TABLE orders (
    id UUID PRIMARY KEY,
    user_id UUID NOT NULL,
    description VARCHAR(255) NOT NULL,
    amount NUMERIC(10, 2) NOT NULL,
    status VARCHAR(20) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT fk_orders_user FOREIGN KEY (user_id) REFERENCES users (id)
);

CREATE TABLE receipts (
    id UUID PRIMARY KEY,
    order_id UUID NOT NULL UNIQUE,
    s3_key VARCHAR(255) NOT NULL,
    file_url VARCHAR(500) NOT NULL,
    generated_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT fk_receipts_order FOREIGN KEY (order_id) REFERENCES orders (id)
);

CREATE INDEX idx_orders_user_id ON orders (user_id);