# Pugazh Tex – Premium E-Commerce Storefront & Authentication Architecture

## 1. Executive Summary & Brand Identity
Pugazh Tex is an esteemed women-owned silk saree boutique located in Chinthamaniyur (Omalur VIA), Salem district, Tamil Nadu. This project is a modern, responsive, multi-page e-commerce application with customer authentication, route protection, interactive shopping bag, multi-step demo checkout, and customer account dashboard.

### Brand Color Distribution
- **Burgundy (`#5B1723`) – 40%**: Navbar, footer, primary buttons, hero contrast, badges.
- **Champagne (`#EFE7D6`) – 40%**: Luxury boutique backgrounds, section backdrops, product card surfaces.
- **White (`#FFFFFF`) – 20%**: Supporting forms, content modals, specification sheets, item cards.
- **Gold (`#D4AF37`) – Supporting**: Icons, borders, highlights, ratings, decorative motifs.
- **Brown (`#3E2723`) – Supporting**: Editorial headings, deep text contrast, refined navigation typography.

### Typography
- **Headings**: Lora (classic South Indian editorial serif).
- **Body & Controls**: Manrope (clean, legible contemporary sans-serif).

---


## 2. Architecture & File Structure

```
pugazhtex/
├── index.html                     # Main entry HTML with Google Fonts & theme meta
├── package.json                   # Project scripts and Vite 6 build configuration
├── vite.config.js                 # Vite configuration
├── public/
│   ├── favicon.svg                # Brand favicon in Burgundy and Gold
│   ├── pugazhtex-mark.svg         # SVG Brand icon mark
│   └── images/                    # High-res curated South Indian silk saree imagery
│       ├── pugazh-royal-blue-copper-zari.jpg  # Authentic Showroom Exclusive Royal Blue & Copper Zari
│       ├── pugazh-emerald-mango-zari.jpg     # Authentic Showroom Exclusive Emerald Green Mango Zari
│       ├── pugazh-olive-crimson-brocade.jpg  # Authentic Bridal Signature Olive Gold & Crimson Korvai
│       ├── hero-banner.jpg
│       ├── pure-silk-crimson.jpg
│       ├── pure-silk-violet.jpg
│       ├── pure-silk-emerald.jpg
│       ├── handloom-mustard.jpg
│       ├── collection-handloom.jpg
│       ├── collection-trending.webp
│       ├── trending-pastel.jpg
│       ├── wedding-muhurtham.jpg
│       ├── wedding-magenta.jpg
│       └── boutique-story.jpg
└── src/
    ├── main.js                    # Global entry loading styles and app initiator
    ├── app.js                     # Initializes demo seeds and mounts AppRouter
    ├── router.js                  # Hash-based SPA Router with route guards & redirect memory
    ├── styles.css                 # Complete design system tokens, layout & responsive styles
    ├── components/
    │   ├── navbar.js              # Header, announcement bar, drawer menu & auth status
    │   ├── footer.js              # Burgundy & Gold footer with store details & maps links
    │   └── toast.js               # Accessible toast notification system
    ├── services/
    │   ├── auth.js                # Web Crypto SHA-256 auth, session persistence, demo seed
    │   ├── cart.js                # Reactive shopping bag and wishlist state manager
    │   ├── orders.js              # Order placement, reference generation & history store
    │   └── reviews.js             # Google 4.9★ reviews & visitor review submission engine
    ├── data/
    │   └── products.js            # Curated catalog across 4 categories with rich specs
    └── pages/
        ├── home.js                # Public 11-section landing page
        ├── collections.js         # Dedicated collections page with category filter & sort
        ├── productDetail.js       # Gallery thumbnails, full specs, quantity picker & add to cart
        ├── cart.js                # Line-item cart manager with subtotal and validation
        ├── checkout.js            # Multi-step checkout with delivery/pickup preference
        ├── auth.js                # Login, Sign Up (strength indicator) & Forgot Password
        ├── account.js             # My Account dashboard (Overview, Orders, Wishlist, Profile)
        └── info.js                # About Us, Our Story, Reviews feed & Contact pages
```

---

## 3. Key Workflows & Features

### Public Landing Page (`#/`)
- Accessible without login.
- 11 distinct sections:
  1. Announcement bar (`✳ A little silk, a lot of heart · Chinthamaniyur`).
  2. Responsive navigation bar with cart badge and dynamic login/account pill.
  3. Hero banner with South Indian silk photography and prominent "Shop Now" CTA.
  4. Boutique introduction and brand story with horizontal saree motif.
  5. Featured saree collections preview with category cards.
  6. Why Choose Pugazh Tex section highlighting women-owned heritage.
  7. Store services (in-store browsing, showroom pickup, delivery, styling guidance).
  8. Verified Google reviews (4.9★ / 209 reviews) with interactive slider.
  9. Boutique location with embedded Google Maps (`2/3/1, Raja Veethi Road, Chinthamaniyur`).
  10. Direct contact information and tap-to-call (`+919443118717`).
  11. Premium Burgundy & Gold footer with opening hours and quick links.

### Authentication System
- **Provider**: Web Crypto API (`crypto.subtle`) SHA-256 with unique per-user salts. No plaintext passwords stored.
- **Login (`#/login`)**: Email/phone, password with show/hide toggle, remember me option, forgot password link, input validation.
- **Sign Up (`#/signup`)**: Name, email, mobile phone, live password strength meter, confirm password, terms checkbox.
- **Forgot Password (`#/forgot-password`)**: Password recovery request simulation.
- **Persistence**: Session tokens stored with expiration in `localStorage` (if remember me is checked) or `sessionStorage`. Survives browser refresh.
- **Demo Account**: Seeded automatically on startup (`priya@example.com` / `Priya@123`).

### Protected Route Guards
- Protected pages: `#/collections`, `#/product/:id`, `#/cart`, `#/checkout`, `#/account`, `#/wishlist`, `#/orders`.
- Unauthenticated visitors clicking protected routes are redirected to `#/login?returnUrl=...`.
- After successful login or registration, users are automatically routed back to the originally requested destination.
- Authenticated visitors navigating directly or refreshing pages stay logged in without repeated prompts.
- Logging out clears the session securely and redirects to the public landing page `#/`.

### Dedicated Collections & Category Pages
- Four distinct categories: Pure Silk, Handloom, Trending Now, Wedding Edit.
- Real-time search query filtering and sorting (Price Low to High, Price High to Low, Customer Rating).
- Product cards with high-res photography, silk mark indicators, pricing, wishlist toggles, and view details buttons.

### Product Detail Page
- Multiple product thumbnails with interactive main image switcher.
- Detailed textile specifications: Fabric purity, zari certification, saree length, blouse piece details, origin, and wash care.
- Real-time quantity selector, Add to Bag, Add to Wishlist, and direct Call for Enquiry actions.
- Related products recommendations within the same category.

### Shopping Bag & Checkout
- Itemized bag with increment, decrement, and remove controls.
- Automatic subtotal, shipping calculation, and savings summary.
- Multi-step checkout with Showroom Pickup vs Doorstep Courier delivery options.
- Order notes capture and order reference generation (`PT-2026-XXXXXX`).
- Explicit demo simulation disclaimer indicating ready architecture for future Razorpay integration.
- Placed orders are saved to the authenticated customer's account order history.

### Customer Account Dashboard
- Tabbed interface:
  - **Overview**: Welcome banner, quick stats (orders, wishlist items, saved address), recent order preview.
  - **My Orders**: Past orders with itemized breakdown, order reference, status badge, and dates.
  - **Wishlist**: Grid of saved favourite sarees with direct move-to-cart actions.
  - **Profile & Address**: Editable customer contact details and delivery shipping address.
  - **Logout**: Secure session termination.

### Authentic Showroom Sample Images Integration
- **Showroom Imagery**: High-resolution photography of Pugazh Tex boutique sarees integrated directly into the catalog and storytelling surfaces:
  1. `pugazh-royal-blue-copper-zari.jpg`: Pure Kanchipuram silk drenched in electric royal blue with copper-gold zari brocade (Featured on Homepage, Pure Silk Category Card, Story Page, and Product Catalog).
  2. `pugazh-emerald-mango-zari.jpg`: Traditional forest emerald silk featuring tested gold zari temple mango buttas (Featured as Story section ambient watermark, Story Page gallery, and Product Catalog).
  3. `pugazh-olive-crimson-brocade.jpg`: Auspicious dual-tone olive gold and heavy crimson red bridal korvai brocade (Featured on Homepage Wedding Edit Category Card, Story Page, and Product Catalog).
- **Product Catalog Entries**:
  - `silk-pugazh-royal-blue` (₹13,500 / "SHOWROOM EXCLUSIVE")
  - `silk-pugazh-emerald-mango` (₹14,200 / "HERITAGE MASTERPIECE")
  - `wedding-pugazh-olive-crimson` (₹17,800 / "BRIDAL SIGNATURE")
- **Multi-angle Galleries**: Interactive cross-referencing galleries allowing customers to preview rich border and pallu angles on detail pages.
