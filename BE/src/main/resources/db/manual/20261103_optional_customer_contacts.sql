-- Existing MySQL databases: allow CCCD accounts to add contact details later.
-- This changes nullability only; existing values are preserved.
ALTER TABLE users
    MODIFY COLUMN email VARCHAR(255) NULL DEFAULT NULL,
    MODIFY COLUMN phone VARCHAR(255) NULL DEFAULT NULL;
