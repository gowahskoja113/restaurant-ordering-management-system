CREATE TABLE service_requests (
    id         BIGINT IDENTITY (1,1) NOT NULL PRIMARY KEY,
    session_id BIGINT                NOT NULL CONSTRAINT fk_requests_session REFERENCES table_sessions (id),
    type       VARCHAR(30)           NOT NULL,
    status     VARCHAR(20)           NOT NULL,
    handled_by BIGINT                NULL CONSTRAINT fk_requests_handled_by REFERENCES users (id),
    handled_at DATETIMEOFFSET(6)     NULL,
    created_at DATETIMEOFFSET(6)     NOT NULL,
    updated_at DATETIMEOFFSET(6)     NOT NULL
);
CREATE INDEX ix_requests_session ON service_requests (session_id);
CREATE UNIQUE INDEX uk_requests_pending ON service_requests (session_id, type) WHERE status = 'PENDING';

CREATE TABLE notifications (
    id           BIGINT IDENTITY (1,1) NOT NULL PRIMARY KEY,
    type         VARCHAR(30)           NOT NULL,
    message      NVARCHAR(255)         NOT NULL,
    for_kitchen  BIT                   NOT NULL,
    for_waiter   BIT                   NOT NULL,
    table_number NVARCHAR(20)          NOT NULL,
    session_id   BIGINT                NOT NULL CONSTRAINT fk_notifications_session REFERENCES table_sessions (id),
    order_id     BIGINT                NULL CONSTRAINT fk_notifications_order REFERENCES orders (id),
    created_at   DATETIMEOFFSET(6)     NOT NULL,
    updated_at   DATETIMEOFFSET(6)     NOT NULL
);
CREATE INDEX ix_notifications_created ON notifications (created_at DESC);

CREATE TABLE payments (
    id                  BIGINT IDENTITY (1,1) NOT NULL PRIMARY KEY,
    session_id          BIGINT                NOT NULL CONSTRAINT fk_payments_session REFERENCES table_sessions (id),
    amount              DECIMAL(14, 2)        NOT NULL,
    method              VARCHAR(20)           NOT NULL,
    status              VARCHAR(20)           NOT NULL,
    provider_order_code BIGINT                NULL,
    checkout_url        NVARCHAR(500)         NULL,
    qr_code             NVARCHAR(1000)        NULL,
    paid_at             DATETIMEOFFSET(6)     NULL,
    confirmed_by        BIGINT                NULL CONSTRAINT fk_payments_confirmed_by REFERENCES users (id),
    created_at          DATETIMEOFFSET(6)     NOT NULL,
    updated_at          DATETIMEOFFSET(6)     NOT NULL
);
CREATE INDEX ix_payments_session ON payments (session_id);
CREATE INDEX ix_payments_paid_at ON payments (status, paid_at);
CREATE UNIQUE INDEX uk_payments_pending ON payments (session_id) WHERE status = 'PENDING';
CREATE UNIQUE INDEX uk_payments_provider_code ON payments (provider_order_code) WHERE provider_order_code IS NOT NULL;
