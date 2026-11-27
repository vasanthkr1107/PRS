-- =============================================================================
-- Flyway Migration V6: Performance Indexes for Paginated & Filtered Queries
-- =============================================================================

CREATE INDEX idx_orders_status_created
    ON orders (status, created_at);

CREATE INDEX idx_orders_user_created
    ON orders (user_id, created_at);

CREATE INDEX idx_products_in_stock
    ON products (in_stock);

CREATE INDEX idx_products_is_featured
    ON products (is_featured);

CREATE INDEX idx_products_is_trending
    ON products (is_trending);

CREATE INDEX idx_products_category_id
    ON products (category_id);

CREATE INDEX idx_enquiries_user_created
    ON enquiries (user_id, created_at);

CREATE INDEX idx_notifications_created_at
    ON notifications (created_at);

CREATE INDEX idx_order_items_product_image
    ON order_items (product_image);

CREATE INDEX idx_users_role_created
    ON users (role, created_at);
