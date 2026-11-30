-- =============================================================================
-- Production-Only Cleanup Migration (classpath:db/prod-cleanup)
-- Version V8 (follows existing db/migration/V7__user_profile_image.sql)
--
-- Removes ONLY demo/sample member accounts seeded by V2__seed_data.sql
-- (currently: priya@example.com) along with their dependent rows.
--
-- SAFETY GUARANTEES:
--   - NEVER deletes any ADMIN user (enforced via role <> 'ADMIN').
--   - NEVER modifies products, categories, product_images, or reviews.
--   - Idempotent: safe to run whether demo accounts have 0 or many child rows.
-- =============================================================================

-- 1. Notifications linked to demo member orders/enquiries or addressed to demo member
DELETE FROM notifications
WHERE reference_id IN (
    SELECT o.order_reference
    FROM orders o
    INNER JOIN users u ON o.user_id = u.id
    WHERE u.email IN ('priya@example.com')
      AND u.role <> 'ADMIN'
)
OR reference_id IN (
    SELECT e.enquiry_reference
    FROM enquiries e
    INNER JOIN users u ON e.user_id = u.id
    WHERE u.email IN ('priya@example.com')
      AND u.role <> 'ADMIN'
)
OR recipient IN (
    SELECT u.email
    FROM users u
    WHERE u.email IN ('priya@example.com')
      AND u.role <> 'ADMIN'
)
OR recipient IN (
    SELECT u.phone
    FROM users u
    WHERE u.email IN ('priya@example.com')
      AND u.role <> 'ADMIN'
);

-- 2. Enquiry messages sent by or belonging to demo member enquiries
DELETE FROM enquiry_messages
WHERE sender_id IN (
    SELECT id FROM users
    WHERE email IN ('priya@example.com')
      AND role <> 'ADMIN'
)
OR enquiry_id IN (
    SELECT e.id
    FROM enquiries e
    INNER JOIN users u ON e.user_id = u.id
    WHERE u.email IN ('priya@example.com')
      AND u.role <> 'ADMIN'
);

-- 3. Enquiries belonging to demo member
DELETE FROM enquiries
WHERE user_id IN (
    SELECT id FROM users
    WHERE email IN ('priya@example.com')
      AND role <> 'ADMIN'
);

-- 4. Order items belonging to demo member orders
DELETE FROM order_items
WHERE order_id IN (
    SELECT o.id
    FROM orders o
    INNER JOIN users u ON o.user_id = u.id
    WHERE u.email IN ('priya@example.com')
      AND u.role <> 'ADMIN'
);

-- 5. Orders belonging to demo member
DELETE FROM orders
WHERE user_id IN (
    SELECT id FROM users
    WHERE email IN ('priya@example.com')
      AND role <> 'ADMIN'
);

-- 6. Cart items belonging to demo member carts
DELETE FROM cart_items
WHERE cart_id IN (
    SELECT c.id
    FROM cart c
    INNER JOIN users u ON c.user_id = u.id
    WHERE u.email IN ('priya@example.com')
      AND u.role <> 'ADMIN'
);

-- 7. Cart rows belonging to demo member
DELETE FROM cart
WHERE user_id IN (
    SELECT id FROM users
    WHERE email IN ('priya@example.com')
      AND role <> 'ADMIN'
);

-- 8. Wishlist rows belonging to demo member
DELETE FROM wishlist
WHERE user_id IN (
    SELECT id FROM users
    WHERE email IN ('priya@example.com')
      AND role <> 'ADMIN'
);

-- 9. Saved addresses belonging to demo member
DELETE FROM addresses
WHERE user_id IN (
    SELECT id FROM users
    WHERE email IN ('priya@example.com')
      AND role <> 'ADMIN'
);

-- 10. Password reset tokens belonging to demo member
DELETE FROM password_reset_tokens
WHERE user_id IN (
    SELECT id FROM users
    WHERE email IN ('priya@example.com')
      AND role <> 'ADMIN'
);

-- 11. Finally delete ONLY the demo member account(s) (never ADMIN)
-- Note: reviews.user_id uses ON DELETE SET NULL, so no reviews are ever deleted.
DELETE FROM users
WHERE email IN ('priya@example.com')
  AND role <> 'ADMIN';
