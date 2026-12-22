CREATE TABLE categories (
    id          BIGINT IDENTITY (1,1) NOT NULL PRIMARY KEY,
    name        NVARCHAR(100)         NOT NULL CONSTRAINT uk_categories_name UNIQUE,
    description NVARCHAR(500)         NULL,
    status      VARCHAR(20)           NOT NULL,
    created_at  DATETIMEOFFSET(6)     NOT NULL,
    updated_at  DATETIMEOFFSET(6)     NOT NULL
);

CREATE TABLE foods (
    id          BIGINT IDENTITY (1,1) NOT NULL PRIMARY KEY,
    -- Collation AI (accent-insensitive) để gõ "pho" vẫn tìm ra "Phở"
    name        NVARCHAR(150) COLLATE Latin1_General_100_CI_AI NOT NULL,
    description NVARCHAR(1000)        NULL,
    price       DECIMAL(12, 2)        NOT NULL CONSTRAINT ck_foods_price CHECK (price > 0),
    image_url   NVARCHAR(500)         NULL,
    status      VARCHAR(20)           NOT NULL,
    deleted     BIT                   NOT NULL CONSTRAINT df_foods_deleted DEFAULT 0,
    category_id BIGINT                NOT NULL CONSTRAINT fk_foods_category REFERENCES categories (id),
    created_at  DATETIMEOFFSET(6)     NOT NULL,
    updated_at  DATETIMEOFFSET(6)     NOT NULL
);
CREATE INDEX ix_foods_category ON foods (category_id, deleted);
