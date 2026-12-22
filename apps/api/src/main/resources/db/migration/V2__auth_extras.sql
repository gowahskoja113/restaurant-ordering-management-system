-- NVARCHAR để lưu được tiếng Việt có dấu
ALTER TABLE users ALTER COLUMN full_name NVARCHAR(100) NOT NULL;
ALTER TABLE roles ALTER COLUMN description NVARCHAR(255) NULL;

-- Tăng giá trị này để vô hiệu hoá mọi JWT đã cấp (đổi mật khẩu)
ALTER TABLE users ADD token_version INT NOT NULL CONSTRAINT df_users_token_version DEFAULT 0;

-- SQL Server coi NULL là trùng nhau trong UNIQUE thường, nên dùng filtered index cho email
IF NOT EXISTS (SELECT 1 FROM sys.indexes i
               JOIN sys.index_columns ic ON ic.object_id = i.object_id AND ic.index_id = i.index_id
               JOIN sys.columns c ON c.object_id = ic.object_id AND c.column_id = ic.column_id
               WHERE i.object_id = OBJECT_ID('users') AND i.is_unique = 1 AND i.has_filter = 1 AND c.name = 'email')
    EXEC ('CREATE UNIQUE INDEX uk_users_email ON users (email) WHERE email IS NOT NULL');

-- JWT đã logout trước khi hết hạn
CREATE TABLE revoked_tokens (
    jti        VARCHAR(36)       NOT NULL PRIMARY KEY,
    expires_at DATETIMEOFFSET(6) NOT NULL
);
