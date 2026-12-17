ALTER TABLE users
    RENAME COLUMN blocked_until TO suspended_until;

UPDATE users
SET status = 'ACTIVE'
WHERE status = 'BLOCKED'
    AND suspended_until IS NOT NULL;
