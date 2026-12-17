ALTER TABLE users
ADD COLUMN is_platform_account BOOLEAN NOT NULL DEFAULT FALSE;

CREATE UNIQUE INDEX unique_platform_account
ON users (is_platform_account)
WHERE is_platform_account = TRUE;

ALTER TABLE users
ADD CONSTRAINT valid_platform_account
CHECK (
    NOT is_platform_account
    OR (
        role = 'FINANCE'
        AND status = 'BLOCKED'
    )
);

INSERT INTO users (
    full_name,
    phone,
    national_id,
    password_hash,
    role,
    verification_level,
    status,
    is_platform_account
)
VALUES (
    'PayLink Platform',
    'PLATFORM_SYSTEM',
    'PLATFORM',
    '!DISABLED!',
    'FINANCE',
    'VERIFIED',
    'BLOCKED',
    TRUE
);

INSERT INTO wallets (
    user_id,
    currency
)
SELECT id, 'EGP'
FROM users
WHERE is_platform_account = TRUE;
