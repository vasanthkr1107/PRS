-- =============================================================================
-- Pugazh Tex Saree Boutique - Seed Data (Categories, Products, Initial Member)
-- =============================================================================

-- 1. Categories
INSERT INTO categories (id, label, description, display_order) VALUES
('silk', 'Pure Silk', 'Timeless heirlooms woven with pure mulberry silk and intricate gold zari borders.', 1),
('handloom', 'Handloom', 'Artisan-spun textures and breathable cotton-silks woven on traditional village looms.', 2),
('trending', 'Trending Now', 'Contemporary palettes, pastel dual-tones and lightweight festive drapes.', 3),
('wedding', 'Wedding Edit', 'Grand bridal muhurtham weaves, rich korvai brocades and celebration keepsakes.', 4)
ON DUPLICATE KEY UPDATE label=VALUES(label);

-- 2. Products
INSERT INTO products (
    id, name, category_id, price, discount_price, tag, image, description,
    fabric, zari, color, blouse_piece, length, care, origin,
    stock_quantity, in_stock, is_featured, is_trending, rating, reviews_count
) VALUES
(
    'silk-pugazh-royal-blue',
    'Pugazh Signature Royal Blue & Copper Zari Silk',
    'silk',
    13500.00,
    15500.00,
    'SHOWROOM EXCLUSIVE',
    '/images/pugazh-royal-blue-copper-zari.jpg',
    'An authentic Pugazh Tex showroom exclusive. Pure Kanchipuram silk drenched in electric royal blue, woven with elaborate copper-rose gold zari paisleys, diamond brocade pallu, and accompanied by folded contrast blouse combinations.',
    '100% Pure Mulberry Silk (Silk Mark Certified)',
    'Tested Copper-Gold & Rose-Zari Floral Vines with Diamond Brocade',
    'Royal Blue with Copper-Gold & Dual-Tone Accents',
    'Includes 0.8m unstitched designer contrast blouse piece',
    '6.2 meters (including blouse piece)',
    'Dry clean only. Preserve in soft muslin cloth.',
    'Pugazh Tex Master Weaves, Chinthamaniyur, Tamil Nadu',
    8,
    TRUE,
    TRUE,
    TRUE,
    5.0,
    46
),
(
    'silk-pugazh-emerald-mango',
    'Pugazh Emerald Green Traditional Mango Zari Silk',
    'silk',
    14200.00,
    16800.00,
    'HERITAGE MASTERPIECE',
    '/images/pugazh-emerald-mango-zari.jpg',
    'Deep forest emerald green pure silk featuring iconic gold tested mango (Manga) and Annapakshi zari buttas with an opulent temple pallu and ornate scalloped gold border.',
    'Pure Kanchipuram Mulberry Silk (Silk Mark Certified)',
    'Authentic Tested Gold Zari with Traditional Mango & Floral Jaal',
    'Deep Emerald Green with Rich Golden Zari',
    'Includes 0.8m unstitched matching pure silk blouse piece',
    '6.2 meters (including blouse piece)',
    'Strictly dry clean only. Wrap in soft cotton muslin.',
    'Pugazh Tex Master Weaves, Chinthamaniyur, Tamil Nadu',
    6,
    TRUE,
    TRUE,
    FALSE,
    5.0,
    52
),
(
    'wedding-pugazh-olive-crimson',
    'Pugazh Olive Gold & Crimson Brocade Muhurtham Silk',
    'wedding',
    17800.00,
    21000.00,
    'BRIDAL SIGNATURE',
    '/images/pugazh-olive-crimson-brocade.jpg',
    'Quintessential bridal grandeur from Pugazh Tex. Dual-tone olive gold body paired with an auspicious crimson red heavy bridal zari brocade pallu, complete with matching contrast color swatches.',
    'Authentic 3-Ply Pure Kanchipuram Bridal Silk (Silk Mark Certified)',
    'Pure Gold Tested Zari Korvai Brocade with Temple Borders',
    'Olive Gold with Auspicious Crimson Red Pallu',
    'Includes 1.0m heavy bridal brocade silk blouse piece',
    '6.3 meters (including bridal blouse piece)',
    'Store wrapped in unbleached cotton muslin. Professional dry clean.',
    'Pugazh Tex Master Weaves, Chinthamaniyur, Tamil Nadu',
    5,
    TRUE,
    TRUE,
    TRUE,
    5.0,
    64
),
(
    'silk-kanchipuram-crimson',
    'Kanchipuram Crimson Royal Zari Silk',
    'silk',
    14800.00,
    17500.00,
    'BESTSELLER',
    '/images/pure-silk-crimson.jpg',
    'An heirloom masterpiece woven from pure mulberry silk, drenched in auspicious crimson red with magnificent temple zari borders and heavy peacock brocade pallu.',
    '100% Pure Mulberry Silk (Silk Mark Certified)',
    'Authentic Gold Tested Zari with traditional Annapakshi & Mayil motifs',
    'Auspicious Crimson Red with Gold Zari Pallu',
    'Includes 0.8m unstitched pure silk contrast blouse piece',
    '6.2 meters (including blouse piece)',
    'Dry clean only. Store wrapped in pure unbleached cotton muslin.',
    'Pugazh Tex Master Weaves, Salem Cluster, Tamil Nadu',
    12,
    TRUE,
    TRUE,
    FALSE,
    4.9,
    48
),
(
    'silk-royal-violet',
    'Royal Violet Temple Border Kanchi Silk',
    'silk',
    13200.00,
    15000.00,
    'HERITAGE',
    '/images/pure-silk-violet.jpg',
    'Regal violet pure silk drape accented with subtle copper-gold dual tone sheen and historic temple gopuram border patterns.',
    'Pure Kanchipuram Mulberry Silk (Silk Mark Certified)',
    'Copper-Gold Zari with Rudraksha & Gopuram border geometry',
    'Deep Royal Violet with Gold Zari Edge',
    'Includes 0.8m unstitched matching violet silk blouse piece',
    '6.2 meters (including blouse piece)',
    'Dry clean only. Air out in shade once every six months.',
    'Pugazh Tex Heritage Weavers, Chinthamaniyur',
    9,
    TRUE,
    FALSE,
    FALSE,
    4.8,
    31
),
(
    'handloom-mustard-cotton',
    'Salem Handloom Mustard Zari Border Saree',
    'handloom',
    3450.00,
    4200.00,
    'ARTISAN WEAVE',
    '/images/handloom-mustard.jpg',
    'Lightweight, breathable cotton-silk handloom woven by master artisan families in Salem district. Radiant mustard body with contrasting rust zari border.',
    'Fine 80s Count Combed Cotton with Silk Weft',
    'Delicate Tested Zari Temple Buttas',
    'Warm Mustard Yellow with Rust Orange Borders',
    'Includes 0.8m unstitched printed handloom blouse piece',
    '6.2 meters (including blouse piece)',
    'Gentle hand wash in cold water using mild shampoo or dry clean.',
    'Salem Handloom Weavers Cooperative, Tamil Nadu',
    15,
    TRUE,
    FALSE,
    FALSE,
    4.7,
    19
),
(
    'handloom-chettinad-cotton',
    'Traditional Chettinad Contrast Border Cotton',
    'handloom',
    2850.00,
    3500.00,
    'SUMMER EDIT',
    '/images/collection-handloom.jpg',
    'Earth-toned textural drape woven from indigenous South Indian cotton. Renowned for its firm drape, exceptional breathability, and rustic colour depth.',
    '100% Pure Organic Village Loom Cotton',
    'Traditional Thread-work Rettai Pettu Borders (No metallic zari)',
    'Earthy Terracotta & Indigo Dual Tone',
    'Includes 0.8m unstitched contrast striped blouse piece',
    '6.2 meters (including blouse piece)',
    'Hand wash with mild liquid detergent. Dry in gentle shade.',
    'Chettinad Looms, Tamil Nadu',
    14,
    TRUE,
    FALSE,
    FALSE,
    4.9,
    27
),
(
    'trending-blush-organza',
    'Pastel Blush Pink Embroidered Tissue Silk',
    'trending',
    6400.00,
    7800.00,
    'TRENDING',
    '/images/collection-trending.webp',
    'Contemporary sheer tissue silk woven with delicate champagne micro-zari threads and subtle tone-on-tone botanical thread embroidery along scalloped borders.',
    'Pure Organza Silk with Lurex Zari Sheer',
    'Champagne Muted Micro-Zari with Thread Embroidery',
    'Blush Pink & Rose Champagne Gold',
    'Includes 0.8m unstitched raw silk designer blouse piece',
    '5.5 meters saree + 0.8m blouse piece',
    'Strictly dry clean only. Do not iron directly on metallic zari.',
    'Modern Loom Atelier, Tamil Nadu',
    10,
    TRUE,
    FALSE,
    TRUE,
    4.8,
    36
),
(
    'wedding-korvai-muhurtham',
    'Salem Bridal Korvai Grand Muhurtham Silk',
    'wedding',
    21500.00,
    25000.00,
    'BRIDAL HEIRLOOM',
    '/images/wedding-muhurtham.jpg',
    'The pinnacle of South Indian bridal craftsmanship. Authentic Korvai technique where body and grand borders are interlocked by hand on twin pit looms.',
    'Heavy 4-Ply Pure Kanchipuram Bridal Silk (Silk Mark Certified)',
    'Pure Gold Tested Zari Korvai Brocade with Vairaoosi checks',
    'Auspicious Sindoor Red with Emerald Contrast Korvai Border',
    'Includes 1.0m heavy brocade pure silk bridal blouse piece',
    '6.3 meters (including bridal blouse piece)',
    'Wrap in soft unbleached cotton. Preserve dry clean only.',
    'Master Weaver Family, Salem District, Tamil Nadu',
    4,
    TRUE,
    FALSE,
    TRUE,
    5.0,
    59
)
ON DUPLICATE KEY UPDATE name=VALUES(name);

-- 3. Product Gallery Images
INSERT INTO product_images (product_id, image_url, display_order) VALUES
('silk-pugazh-royal-blue', '/images/pugazh-royal-blue-copper-zari.jpg', 1),
('silk-pugazh-royal-blue', '/images/pugazh-emerald-mango-zari.jpg', 2),
('silk-pugazh-royal-blue', '/images/pugazh-olive-crimson-brocade.jpg', 3),

('silk-pugazh-emerald-mango', '/images/pugazh-emerald-mango-zari.jpg', 1),
('silk-pugazh-emerald-mango', '/images/pugazh-royal-blue-copper-zari.jpg', 2),
('silk-pugazh-emerald-mango', '/images/pugazh-olive-crimson-brocade.jpg', 3),

('wedding-pugazh-olive-crimson', '/images/pugazh-olive-crimson-brocade.jpg', 1),
('wedding-pugazh-olive-crimson', '/images/pugazh-emerald-mango-zari.jpg', 2),
('wedding-pugazh-olive-crimson', '/images/pugazh-royal-blue-copper-zari.jpg', 3),

('silk-kanchipuram-crimson', '/images/pure-silk-crimson.jpg', 1),
('silk-kanchipuram-crimson', '/images/wedding-muhurtham.jpg', 2),
('silk-kanchipuram-crimson', '/images/pure-silk-violet.jpg', 3),

('wedding-korvai-muhurtham', '/images/wedding-muhurtham.jpg', 1),
('wedding-korvai-muhurtham', '/images/pure-silk-crimson.jpg', 2),
('wedding-korvai-muhurtham', '/images/wedding-magenta.jpg', 3);

-- 4. Initial Demo Member Account (priya@example.com / Priya@123)
-- BCrypt hash for 'Priya@123': $2a$10$7zB3cW9Wn2r3Wn0Y5jYdO.c4A2iS4nFqPz1rQ8bQ2yWb9tJ3e9jC6
INSERT INTO users (full_name, email, phone, password_hash, role, account_status)
VALUES (
    'Priya Sundaram',
    'priya@example.com',
    '9876543210',
    '$2a$10$7zB3cW9Wn2r3Wn0Y5jYdO.c4A2iS4nFqPz1rQ8bQ2yWb9tJ3e9jC6',
    'MEMBER',
    'ACTIVE'
)
ON DUPLICATE KEY UPDATE full_name=VALUES(full_name);

-- Create initial Cart for Priya
INSERT INTO cart (user_id)
SELECT id FROM users WHERE email = 'priya@example.com'
ON DUPLICATE KEY UPDATE user_id=VALUES(user_id);

-- 5. Seed Initial Reviews (Website Community Reviews)
INSERT INTO reviews (author_name, rating, comment, is_verified) VALUES
('Ranga Vishweshwar', 5, 'Best collection in Chinthamaniyur. Saree design and pure silk material are extraordinary. Hospitality is patient and warm.', TRUE),
('Pra Kas', 5, 'Super service and good approach. They took the time to show multiple contrast pallus without rushing us.', TRUE),
('Swathi Muralidharan', 5, 'Found the perfect muhurtham silk saree for my wedding. The Korvai border and pure tested zari are top notch.', TRUE),
('Reshma Namakkal', 5, 'Women-owned boutique with honest weavers pricing. Best shopping experience in Salem district.', TRUE);
