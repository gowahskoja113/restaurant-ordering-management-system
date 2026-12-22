CREATE SEQUENCE order_code_seq AS BIGINT START WITH 1001 INCREMENT BY 1;

CREATE TABLE orders (
    id                BIGINT IDENTITY (1,1) NOT NULL PRIMARY KEY,
    order_code        BIGINT                NOT NULL CONSTRAINT uk_orders_code UNIQUE,
    session_id        BIGINT                NOT NULL CONSTRAINT fk_orders_session REFERENCES table_sessions (id),
    status            VARCHAR(20)           NOT NULL,
    total_amount      DECIMAL(14, 2)        NOT NULL,
    note              NVARCHAR(500)         NULL,
    cancel_reason     NVARCHAR(255)         NULL,
    -- NULL nếu Guest tự order
    created_by        BIGINT                NULL CONSTRAINT fk_orders_created_by REFERENCES users (id),
    -- Chống tạo trùng khi client gửi lại request
    client_request_id VARCHAR(36)           NOT NULL CONSTRAINT uk_orders_client_request UNIQUE,
    created_at        DATETIMEOFFSET(6)     NOT NULL,
    updated_at        DATETIMEOFFSET(6)     NOT NULL
);
CREATE INDEX ix_orders_session ON orders (session_id);
CREATE INDEX ix_orders_status ON orders (status, created_at);
CREATE INDEX ix_orders_created_at ON orders (created_at);

CREATE TABLE order_items (
    id         BIGINT IDENTITY (1,1) NOT NULL PRIMARY KEY,
    order_id   BIGINT                NOT NULL CONSTRAINT fk_items_order REFERENCES orders (id),
    food_id    BIGINT                NOT NULL CONSTRAINT fk_items_food REFERENCES foods (id),
    -- Tên và giá được chụp lại tại thời điểm order
    food_name  NVARCHAR(150)         NOT NULL,
    unit_price DECIMAL(12, 2)        NOT NULL,
    quantity   INT                   NOT NULL CONSTRAINT ck_items_quantity CHECK (quantity > 0),
    note       NVARCHAR(255)         NULL,
    status     VARCHAR(20)           NOT NULL,
    created_at DATETIMEOFFSET(6)     NOT NULL,
    updated_at DATETIMEOFFSET(6)     NOT NULL
);
CREATE INDEX ix_items_order ON order_items (order_id);
