ALTER TABLE users
    ALTER COLUMN password_hash DROP NOT NULL,
    ADD CONSTRAINT CHECK_NOT_NULL_STAFF_PASSWORD_HASH
        CHECK (
            password_hash IS NOT NULL
                OR (
                account_type = 'STAFF' AND status = 'PENDING_ACTIVATION'
                )
            );