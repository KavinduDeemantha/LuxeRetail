CREATE TABLE orders (
    id UUID PRIMARY KEY,
    user_id VARCHAR(255) NOT NULL,
    status VARCHAR(32) NOT NULL,
    total_amount NUMERIC(19, 2) NOT NULL,
    currency VARCHAR(3) NOT NULL,
    reservation_id UUID,
    idempotency_key VARCHAR(100) NOT NULL,
    request_hash VARCHAR(64) NOT NULL,
    failure_reason VARCHAR(300),
    version BIGINT NOT NULL DEFAULT 0,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL,

    CONSTRAINT uq_orders_user_key
        UNIQUE (user_id, idempotency_key),

    CONSTRAINT ck_orders_total
        CHECK (total_amount >= 0),

    CONSTRAINT ck_orders_status
        CHECK (
            status IN (
                'RESERVING_STOCK',
                'PENDING_PAYMENT',
                'CONFIRMED',
                'CANCELLED'
            )
        )
);

CREATE INDEX idx_orders_user_created
    ON orders(user_id, created_at);

CREATE INDEX idx_orders_recovery
    ON orders(status, updated_at);


CREATE TABLE order_items (
    id UUID PRIMARY KEY,
    order_id UUID NOT NULL,
    product_id BIGINT NOT NULL,
    product_name VARCHAR(255) NOT NULL,
    unit_price NUMERIC(19, 2) NOT NULL,
    quantity INTEGER NOT NULL,

    CONSTRAINT fk_order_items_order
        FOREIGN KEY (order_id) REFERENCES orders(id),

    CONSTRAINT uq_order_items_product
        UNIQUE (order_id, product_id),

    CONSTRAINT ck_order_items_product
        CHECK (product_id > 0),

    CONSTRAINT ck_order_items_price
        CHECK (unit_price >= 0),

    CONSTRAINT ck_order_items_quantity
        CHECK (quantity > 0)
);


CREATE TABLE outbox_events (
    event_id UUID PRIMARY KEY,
    order_id UUID NOT NULL,
    event_type VARCHAR(64) NOT NULL,
    payload TEXT NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    published_at TIMESTAMP WITH TIME ZONE,
    attempts INTEGER NOT NULL DEFAULT 0,
    next_attempt_at TIMESTAMP WITH TIME ZONE NOT NULL,

    CONSTRAINT fk_outbox_order
        FOREIGN KEY (order_id) REFERENCES orders(id),

    CONSTRAINT ck_outbox_attempts
        CHECK (attempts >= 0)
);

CREATE INDEX idx_outbox_pending
    ON outbox_events(published_at, next_attempt_at, created_at);


CREATE TABLE processed_events (
    consumer_name VARCHAR(100) NOT NULL,
    event_id UUID NOT NULL,
    processed_at TIMESTAMP WITH TIME ZONE NOT NULL,

    PRIMARY KEY (consumer_name, event_id)
);