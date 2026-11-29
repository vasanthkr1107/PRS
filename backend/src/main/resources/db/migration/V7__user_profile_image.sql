-- V7: Add optional profile_image path to users table for member and administrator avatars
ALTER TABLE users
    ADD COLUMN profile_image VARCHAR(255) NULL AFTER account_status;
