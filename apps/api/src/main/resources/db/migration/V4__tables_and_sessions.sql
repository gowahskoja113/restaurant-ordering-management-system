CREATE TABLE dining_tables (
    id           BIGINT IDENTITY (1,1) NOT NULL PRIMARY KEY,
    table_number NVARCHAR(20)          NOT NULL,
    capacity     INT                   NOT NULL CONSTRAINT ck_tables_capacity CHECK (capacity > 0),
    status       VARCHAR(30)           NOT NULL,
    qr_token     VARCHAR(36)           NOT NULL CONSTRAINT uk_tables_qr_token UNIQUE,
    deleted      BIT                   NOT NULL CONSTRAINT df_tables_deleted DEFAULT 0,
    created_at   DATETIMEOFFSET(6)     NOT NULL,
    updated_at   DATETIMEOFFSET(6)     NOT NULL
);
CREATE UNIQUE INDEX uk_tables_number ON dining_tables (table_number) WHERE deleted = 0;

CREATE TABLE table_sessions (
    id                  BIGINT IDENTITY (1,1) NOT NULL PRIMARY KEY,
    table_id            BIGINT                NOT NULL CONSTRAINT fk_sessions_table REFERENCES dining_tables (id),
    guest_token         VARCHAR(36)           NOT NULL CONSTRAINT uk_sessions_guest_token UNIQUE,
    status              VARCHAR(20)           NOT NULL,
    payment_in_progress BIT                   NOT NULL CONSTRAINT df_sessions_payment DEFAULT 0,
    started_at          DATETIMEOFFSET(6)     NOT NULL,
    ended_at            DATETIMEOFFSET(6)     NULL,
    created_at          DATETIMEOFFSET(6)     NOT NULL,
    updated_at          DATETIMEOFFSET(6)     NOT NULL
);
CREATE INDEX ix_sessions_table ON table_sessions (table_id);
-- Mỗi bàn tối đa 1 session đang hoạt động
CREATE UNIQUE INDEX uk_sessions_active ON table_sessions (table_id) WHERE status = 'ACTIVE';
