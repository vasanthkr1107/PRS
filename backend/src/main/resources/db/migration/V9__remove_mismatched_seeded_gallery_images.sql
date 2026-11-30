-- V9: Remove mismatched cross-product seeded gallery images from V2__seed_data.sql.
-- Only deletes non-uploaded static fallback secondary rows (file_name IS NULL AND display_order > 1).
-- All admin-uploaded multi-image galleries (file_name IS NOT NULL / /uploads/products/...) remain untouched.
DELETE FROM product_images
WHERE file_name IS NULL
  AND display_order > 1
  AND image_url LIKE '/images/%';
