-- =============================================================================
-- Flyway Migration V4: Automated Enquiry Lifecycle & Product Image Metadata
-- Preserves all existing enquiries, messages, and product images safely.
-- =============================================================================

-- 1. Enquiry lifecycle columns (last_admin_reply_at, closed_at) & indexes
ALTER TABLE enquiries
    ADD COLUMN last_admin_reply_at TIMESTAMP NULL AFTER updated_at,
    ADD COLUMN closed_at TIMESTAMP NULL AFTER last_admin_reply_at;

CREATE INDEX idx_enquiries_status_admin_reply
    ON enquiries (status, last_admin_reply_at);

CREATE INDEX idx_enquiry_messages_enquiry_created
    ON enquiry_messages (enquiry_id, created_at);

-- Normalize legacy AWAITING_ADMIN status rows to NEW without losing data
UPDATE enquiries
SET status = 'NEW'
WHERE status = 'AWAITING_ADMIN';

-- Backfill last_admin_reply_at for any existing REPLIED enquiries from message history
UPDATE enquiries e
SET e.last_admin_reply_at = (
    SELECT MAX(m.created_at)
    FROM enquiry_messages m
    WHERE m.enquiry_id = e.id AND m.sender_role = 'ADMIN'
)
WHERE e.status = 'REPLIED' AND e.last_admin_reply_at IS NULL;

-- Backfill closed_at for any already-closed enquiries
UPDATE enquiries
SET closed_at = COALESCE(updated_at, created_at, CURRENT_TIMESTAMP)
WHERE status = 'CLOSED' AND closed_at IS NULL;

-- 2. Extend existing product_images table with upload metadata & primary flag
ALTER TABLE product_images
    ADD COLUMN file_name VARCHAR(255) NULL AFTER image_url,
    ADD COLUMN content_type VARCHAR(100) NULL AFTER file_name,
    ADD COLUMN file_size BIGINT NULL AFTER content_type,
    ADD COLUMN is_primary BOOLEAN NOT NULL DEFAULT FALSE AFTER display_order,
    ADD COLUMN created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP AFTER is_primary;

CREATE INDEX idx_product_images_product_primary
    ON product_images (product_id, is_primary, display_order);

-- Backfill is_primary = TRUE for existing primary images (display_order = 1)
UPDATE product_images
SET is_primary = TRUE
WHERE display_order = 1;
