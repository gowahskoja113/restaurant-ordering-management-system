-- Dùng IF OBJECT_ID vì các bảng này có thể đã được Hibernate (ddl-auto=update) tạo trước khi có Flyway.
IF OBJECT_ID('roles', 'U') IS NULL
CREATE TABLE roles (
    id          BIGINT IDENTITY (1,1) NOT NULL PRIMARY KEY,
    name        VARCHAR(20)           NOT NULL CONSTRAINT uk_roles_name UNIQUE,
    description VARCHAR(255)          NULL,
    created_at  DATETIMEOFFSET(6)     NOT NULL,
    updated_at  DATETIMEOFFSET(6)     NOT NULL
);

IF OBJECT_ID('users', 'U') IS NULL
CREATE TABLE users (
    id            BIGINT IDENTITY (1,1) NOT NULL PRIMARY KEY,
    username      VARCHAR(50)           NOT NULL CONSTRAINT uk_users_username UNIQUE,
    password_hash VARCHAR(255)          NOT NULL,
    full_name     VARCHAR(100)          NOT NULL,
    email         VARCHAR(100)          NULL,
    phone         VARCHAR(20)           NULL,
    status        VARCHAR(20)           NOT NULL,
    created_at    DATETIMEOFFSET(6)     NOT NULL,
    updated_at    DATETIMEOFFSET(6)     NOT NULL
);

IF OBJECT_ID('user_roles', 'U') IS NULL
CREATE TABLE user_roles (
    user_id BIGINT NOT NULL CONSTRAINT fk_user_roles_user REFERENCES users (id),
    role_id BIGINT NOT NULL CONSTRAINT fk_user_roles_role REFERENCES roles (id),
    PRIMARY KEY (user_id, role_id)
);
