ALTER TABLE idempotency_keys
    ADD COLUMN order_id UUID NOT NULL,
    ADD CONSTRAINT fk_idempotency_order FOREIGN KEY (order_id) REFERENCES orders (id);