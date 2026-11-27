-- Add token_version column to users table for immediate JWT revocation
ALTER TABLE users
    ADD COLUMN token_version INT NOT NULL DEFAULT 0 AFTER account_status;
