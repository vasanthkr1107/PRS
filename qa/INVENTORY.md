# Pugazh Tex — QA Audit & Technical Inventory (Phase 0)

**Date:** November 20, 2026  
**Auditor:** Senior QA & Application-Security Engineer  
**Status:** Phase 0 Complete — ⛔ STOPPED. Awaiting User Confirmation before Phase 1.

---

## 1. Detected Technology Stack

| Layer | Component | Details |
|---|---|---|
| **Frontend Framework** | Vanilla JavaScript (ES Modules) | Client-side SPA routing via `AppRouter` (`src/router.js`), component-driven rendering, no React/Vue/Angular |
| **Frontend Build Tool** | Vite 6.4.6 | `package.json` with scripts `dev`, `build`, `preview`. Dist output bundled to `dist/` |
| **Backend Framework** | Spring Boot 3.3.5 | Java 17, Spring Web, Spring Security 6.3.4, Spring Data JPA, Bean Validation |
| **Security & Auth** | Stateless JWT (io.jsonwebtoken 0.12.5) | BCrypt password hashing, Bearer Token authentication via `Authorization: Bearer <token>`, role-based authorization (`ROLE_ADMIN`, `ROLE_MEMBER`), CSRF disabled for stateless JWT |
| **Database & ORM** | MySQL 8.0 & Hibernate 6.5.3.Final | Dialect: `org.hibernate.dialect.MySQLDialect`, `spring.jpa.hibernate.ddl-auto=none`, HikariCP connection pool |
| **Migration Tool** | Flyway 10.15.2 (Community) | Migrations located at `backend/src/main/resources/db/migration/`: `V1__init_schema.sql` (schema) and `V2__seed_data.sql` (seed data) |
| **Existing Tests** | None (0% Coverage) | `backend/src/test` does not exist (`Test-Path` returned `false`). `pom.xml` contains `spring-boot-starter-test` in scope test, but zero test classes have been authored. `package.json` contains zero test runners. |

---

## 2. API Endpoint Inventory & Security Matrix

The following table documents every REST API endpoint across the 9 controllers and cross-references against `SecurityConfig.java`:

| Controller | Method | Path | Auth / Role | Required Headers / Body | Expected Success | Expected Error Responses |
|---|---|---|---|---|---|---|
| **AuthController** | `POST` | `/api/auth/member/signup` | Public | `MemberSignupRequest` (`fullName`, `email`, `phone`, `password`, `confirmPassword`, `acceptTerms`) | `200 OK` + `AuthResponse` (`token`, `UserDto`) | `400 Bad Request` (mismatch passwords, duplicate email/phone, validation error) |
| **AuthController** | `POST` | `/api/auth/member/login` | Public | `MemberLoginRequest` (`emailOrPhone`, `password`, `rememberMe`) | `200 OK` + `AuthResponse` (`token`, `UserDto`) | `401 Unauthorized` (bad credentials, or if ADMIN attempts login here) |
| **AuthController** | `POST` | `/api/auth/admin/login` | Public | `AdminLoginRequest` (`email`, `password`) | `200 OK` + `AuthResponse` (`token`, `UserDto`) | `401 Unauthorized` (bad credentials, or if non-ADMIN attempts login here) |
| **AuthController** | `GET` | `/api/auth/me` | Authenticated | `Authorization: Bearer <token>` | `200 OK` + `UserDto` | `401 Unauthorized` |
| **AuthController** | `POST` | `/api/auth/forgot-password` | Public | `ForgotPasswordRequest` (`email`) | `200 OK` + `{"message": "..."}` | `400 Bad Request` |
| **AuthController** | `POST` | `/api/auth/reset-password` | Public | `ResetPasswordRequest` (`token`, `newPassword`, `confirmPassword`) | `200 OK` + `{"message": "..."}` | `400 Bad Request` (expired/used/invalid token, password mismatch) |
| **AuthController** | `POST` | `/api/auth/change-password` | Authenticated | `Authorization: Bearer <token>`, `ChangePasswordRequest` (`currentPassword`, `newPassword`, `confirmPassword`) | `200 OK` + `{"message": "..."}` | `400 Bad Request`, `401 Unauthorized` |
| **ProductController** | `GET` | `/api/products` | Public | Query: `category`, `inStock`, `featured`, `trending` | `200 OK` + `List<ProductResponse>` | `500 Internal Server Error` on DB failure |
| **ProductController** | `GET` | `/api/products/{id}` | Public | Path: `id` (e.g. `silk-pugazh-royal-blue`) | `200 OK` + `ProductResponse` | `400 Bad Request` (Throws `IllegalArgumentException` when not found) |
| **ProductController** | `POST` | `/api/admin/products` | `ADMIN` only | `Authorization: Bearer <token>`, `ProductUpsertRequest` | `200 OK` + `ProductResponse` | `401 Unauthorized`, `403 Forbidden`, `400 Bad Request` |
| **ProductController** | `PUT` | `/api/admin/products/{id}` | `ADMIN` only | `Authorization: Bearer <token>`, `ProductUpsertRequest` | `200 OK` + `ProductResponse` | `401`, `403`, `400` |
| **ProductController** | `DELETE` | `/api/admin/products/{id}` | `ADMIN` only | `Authorization: Bearer <token>` | `200 OK` + `{"message": "..."}` | `401`, `403`, `400` |
| **CategoryController** | `GET` | `/api/categories` | Public | None | `200 OK` + `List<CategoryResponse>` | `500` |
| **CategoryController** | `GET` | `/api/categories/{id}` | Public | Path: `id` | `200 OK` + `CategoryResponse` | `400 Bad Request` if not found |
| **CategoryController** | `POST` | `/api/admin/categories` | `ADMIN` only | `Authorization: Bearer <token>`, `CategoryUpsertRequest` (`id`, `label`, `description`, `bannerImage`, `displayOrder`) | `200 OK` + `CategoryResponse` | `401`, `403`, `400` |
| **CategoryController** | `PUT` | `/api/admin/categories/{id}` | `ADMIN` only | `Authorization: Bearer <token>`, `CategoryUpsertRequest` | `200 OK` + `CategoryResponse` | `401`, `403`, `400` |
| **CategoryController** | `DELETE` | `/api/admin/categories/{id}` | `ADMIN` only | `Authorization: Bearer <token>` | `200 OK` + `{"message": "..."}` | `401`, `403`, `400` (blocked if sarees linked) |
| **OrderController** | `POST` | `/api/orders` | `MEMBER` only | `Authorization: Bearer <token>`, `CreateOrderRequest` (`deliveryType`, `customerName`, `customerPhone`, `customerEmail`, `shippingAddress`, `orderNotes`) | `200 OK` + `OrderResponse` | `401`, `403`, `400` (empty cart, out of stock) |
| **OrderController** | `GET` | `/api/orders/my` | `MEMBER` only | `Authorization: Bearer <token>` | `200 OK` + `List<OrderResponse>` | `401`, `403` |
| **OrderController** | `GET` | `/api/orders/{id}` | `MEMBER` / `ADMIN` | `Authorization: Bearer <token>`. Member restricted to own orders (IDOR protection) | `200 OK` + `OrderResponse` | `401`, `403`, `400` (unauthorized access to other member's order) |
| **OrderController** | `GET` | `/api/admin/orders` | `ADMIN` only | `Authorization: Bearer <token>`, Query: `status` (optional) | `200 OK` + `List<OrderResponse>` | `401`, `403` |
| **OrderController** | `PUT` | `/api/admin/orders/{id}/status` | `ADMIN` only | `Authorization: Bearer <token>`, `UpdateOrderStatusRequest` (`status`, `adminNotes`) | `200 OK` + `OrderResponse` | `401`, `403`, `400` (invalid transition, terminal order) |
| **EnquiryController** | `POST` | `/api/enquiries` | `MEMBER` only | `Authorization: Bearer <token>`, `CreateEnquiryRequest` (`productId`, `message`) | `200 OK` + `EnquiryResponse` | `401`, `403`, `400` |
| **EnquiryController** | `GET` | `/api/enquiries/my` | `MEMBER` only | `Authorization: Bearer <token>` | `200 OK` + `List<EnquiryResponse>` | `401`, `403` |
| **EnquiryController** | `GET` | `/api/enquiries/{id}` | `MEMBER` / `ADMIN` | `Authorization: Bearer <token>`. Member restricted to own enquiry | `200 OK` + `EnquiryResponse` | `401`, `403 Forbidden` (if member accesses another's enquiry) |
| **EnquiryController** | `POST` | `/api/enquiries/{id}/messages` | `MEMBER` only | `Authorization: Bearer <token>`, `EnquiryReplyRequest` (`message`) | `200 OK` + `EnquiryResponse` | `401`, `403 Forbidden` |
| **EnquiryController** | `GET` | `/api/admin/enquiries` | `ADMIN` only | `Authorization: Bearer <token>`, Query: `status` (optional) | `200 OK` + `List<EnquiryResponse>` | `401`, `403` |
| **EnquiryController** | `GET` | `/api/admin/enquiries/{id}` | `ADMIN` only | `Authorization: Bearer <token>` | `200 OK` + `EnquiryResponse` | `401`, `403`, `400` |
| **EnquiryController** | `POST` | `/api/admin/enquiries/{id}/reply` | `ADMIN` only | `Authorization: Bearer <token>`, `EnquiryReplyRequest` (`message`) | `200 OK` + `EnquiryResponse` | `401`, `403 Forbidden` (if sender is not admin) |
| **EnquiryController** | `PUT` / `PATCH` | `/api/admin/enquiries/{id}/status` | `ADMIN` only | `Authorization: Bearer <token>`, Query: `status` or JSON body | `200 OK` + `EnquiryResponse` | `401`, `403`, `400` |
| **CartController** | `GET` | `/api/cart` | `MEMBER` only | `Authorization: Bearer <token>` | `200 OK` + `CartResponse` | `401`, `403` |
| **CartController** | `POST` | `/api/cart/items` | `MEMBER` only | `Authorization: Bearer <token>`, `AddToCartRequest` (`productId`, `quantity`) | `200 OK` + `CartResponse` | `401`, `403`, `400` (out of stock) |
| **CartController** | `PUT` | `/api/cart/items/{id}` | `MEMBER` only | `Authorization: Bearer <token>`, `UpdateCartItemRequest` (`quantity`) | `200 OK` + `CartResponse` | `401`, `403`, `400` |
| **CartController** | `DELETE` | `/api/cart/items/{id}` | `MEMBER` only | `Authorization: Bearer <token>`, Path: numeric `id` or string `productId` | `200 OK` + `CartResponse` | `401`, `403`, `400` |
| **CartController** | `DELETE` | `/api/cart` | `MEMBER` only | `Authorization: Bearer <token>` | `200 OK` + `{"message": "..."}` | `401`, `403` |
| **WishlistController** | `GET` | `/api/wishlist` | `MEMBER` only | `Authorization: Bearer <token>` | `200 OK` + `List<ProductResponse>` | `401`, `403` |
| **WishlistController** | `GET` | `/api/wishlist/check/{productId}` | `MEMBER` only | `Authorization: Bearer <token>`, Path: `productId` | `200 OK` + `{"inWishlist": boolean}` | `401`, `403` |
| **WishlistController** | `POST` | `/api/wishlist/{productId}` | `MEMBER` only | `Authorization: Bearer <token>`, Path: `productId` | `200 OK` + `{"message": "..."}` | `401`, `403`, `400` |
| **WishlistController** | `DELETE` | `/api/wishlist/{productId}` | `MEMBER` only | `Authorization: Bearer <token>`, Path: `productId` | `200 OK` + `{"message": "..."}` | `401`, `403` |
| **ReviewController** | `GET` | `/api/reviews` | Public | None | `200 OK` + `List<ReviewResponse>` | `500` |
| **ReviewController** | `POST` | `/api/reviews` | Authenticated | `Authorization: Bearer <token>`, `CreateReviewRequest` (`authorName`, `rating`, `comment`) | `200 OK` + `ReviewResponse` | `401 Unauthorized`, `400 Bad Request` |
| **AdminDashboardController** | `GET` | `/api/admin/dashboard/statistics` | `ADMIN` only | `Authorization: Bearer <token>` | `200 OK` + `DashboardStatsResponse` | `401`, `403` |
| **AdminDashboardController** | `GET` | `/api/admin/dashboard/recent-orders` | `ADMIN` only | `Authorization: Bearer <token>` | `200 OK` + `List<OrderResponse>` | `401`, `403` |
| **AdminDashboardController** | `GET` | `/api/admin/dashboard/recent-enquiries` | `ADMIN` only | `Authorization: Bearer <token>` | `200 OK` + `List<EnquiryResponse>` | `401`, `403` |
| **AdminDashboardController** | `GET` | `/api/admin/dashboard/recent-members` | `ADMIN` only | `Authorization: Bearer <token>` | `200 OK` + `List<UserDto>` | `401`, `403` |
| **AdminDashboardController** | `GET` | `/api/admin/customers` | `ADMIN` only | `Authorization: Bearer <token>` | `200 OK` + `List<UserDto>` | `401`, `403` |
| **AdminDashboardController** | `GET` | `/api/admin/notifications` | `ADMIN` only | `Authorization: Bearer <token>` | `200 OK` + `List<Notification>` | `401`, `403` |

---

## 3. Database Schema, Tables, Relationships & Constraints

Database: MySQL 8.0, Schema: `pugazhtex_db` (Flyway versions 1 & 2 applied).

```mermaid
erDiagram
    users ||--o{ orders : places
    users ||--o{ enquiries : submits
    users ||--o{ reviews : writes
    users ||--o| cart : owns
    users ||--o{ wishlist : saves
    users ||--o{ addresses : has
    users ||--o{ password_reset_tokens : requests
    categories ||--o{ products : classifies
    products ||--o{ product_images : has
    products ||--o{ order_items : contains
    products ||--o{ cart_items : holds
    products ||--o{ enquiries : references
    orders ||--|{ order_items : includes
    cart ||--o{ cart_items : contains
    enquiries ||--|{ enquiry_messages : threads
```

### Table Details:
1. **`users`**:
   - `id` (BIGINT, PK, AUTO_INCREMENT)
   - `full_name` (VARCHAR(150), NOT NULL)
   - `email` (VARCHAR(150), NOT NULL, UNIQUE)
   - `phone` (VARCHAR(20), NOT NULL, UNIQUE)
   - `password_hash` (VARCHAR(255), NOT NULL)
   - `role` (VARCHAR(20), NOT NULL, DEFAULT 'MEMBER')
   - `account_status` (VARCHAR(30), NOT NULL, DEFAULT 'ACTIVE')
   - `admin_single_flag` (TINYINT, GENERATED ALWAYS AS (CASE WHEN role='ADMIN' THEN 1 ELSE NULL END) VIRTUAL)
   - Constraints: `uq_single_admin UNIQUE (admin_single_flag)` guaranteeing at most 1 ADMIN account in MySQL.
2. **`categories`**:
   - `id` (VARCHAR(50), PK)
   - `label` (VARCHAR(100), NOT NULL)
   - `description` (TEXT), `banner_image` (VARCHAR(255)), `display_order` (INT NOT NULL DEFAULT 0)
3. **`products`**:
   - `id` (VARCHAR(100), PK)
   - `name` (VARCHAR(200), NOT NULL), `category_id` (VARCHAR(50), NOT NULL, FK → categories.id ON UPDATE CASCADE)
   - `price` (DECIMAL(10,2), NOT NULL), `discount_price` (DECIMAL(10,2)), `tag` (VARCHAR(50)), `image` (VARCHAR(255), NOT NULL)
   - `stock_quantity` (INT NOT NULL DEFAULT 10), `in_stock` (BOOLEAN NOT NULL DEFAULT TRUE)
   - `is_featured` (BOOLEAN DEFAULT FALSE), `is_trending` (BOOLEAN DEFAULT FALSE)
4. **`product_images`**:
   - `id` (BIGINT, PK), `product_id` (VARCHAR(100), FK → products.id ON DELETE CASCADE), `image_url` (VARCHAR(255)), `display_order` (INT)
5. **`cart`** & **`cart_items`**:
   - `cart`: `id` (BIGINT, PK), `user_id` (BIGINT, UNIQUE, FK → users.id ON DELETE CASCADE)
   - `cart_items`: `id` (BIGINT, PK), `cart_id` (BIGINT, FK → cart.id ON DELETE CASCADE), `product_id` (VARCHAR(100), FK → products.id ON DELETE CASCADE), `quantity` (INT NOT NULL DEFAULT 1). UNIQUE: `(cart_id, product_id)`.
6. **`wishlist`**:
   - `id` (BIGINT, PK), `user_id` (BIGINT, FK → users.id ON DELETE CASCADE), `product_id` (VARCHAR(100), FK → products.id ON DELETE CASCADE). UNIQUE: `(user_id, product_id)`.
7. **`orders`** & **`order_items`**:
   - `orders`: `id` (BIGINT, PK), `order_reference` (VARCHAR(50), UNIQUE, NOT NULL), `user_id` (BIGINT, FK → users.id), `subtotal`, `shipping_fee`, `total_amount`, `status` (VARCHAR(30) NOT NULL DEFAULT 'PENDING'), `delivery_type`, `customer_name`, `customer_phone`, `customer_email`, `shipping_address`, `order_notes`, `admin_notes`.
   - `order_items`: `id` (BIGINT, PK), `order_id` (BIGINT, FK → orders.id ON DELETE CASCADE), `product_id` (VARCHAR(100), FK → products.id), `product_name`, `product_image`, `unit_price`, `quantity`, `line_total`.
8. **`enquiries`** & **`enquiry_messages`**:
   - `enquiries`: `id` (BIGINT, PK), `enquiry_reference` (VARCHAR(50), UNIQUE, NOT NULL), `user_id` (BIGINT, FK → users.id), `product_id` (VARCHAR(100), FK → products.id), `product_name`, `status` (VARCHAR(30) DEFAULT 'NEW').
   - `enquiry_messages`: `id` (BIGINT, PK), `enquiry_id` (BIGINT, FK → enquiries.id ON DELETE CASCADE), `sender_id` (BIGINT, FK → users.id), `sender_role` (VARCHAR(20)), `sender_name`, `message` (TEXT), `created_at` (TIMESTAMP).
9. **`reviews`**:
   - `id` (BIGINT, PK), `user_id` (BIGINT, FK → users.id ON DELETE SET NULL), `author_name`, `rating`, `comment`, `is_verified`.
10. **`notifications`**:
    - `id` (BIGINT, PK), `type`, `recipient`, `subject`, `content`, `status`, `provider`, `error_message`, `reference_id`, `created_at`.
11. **`password_reset_tokens`**:
    - `id` (BIGINT, PK), `user_id` (BIGINT, FK → users.id ON DELETE CASCADE), `token_hash` (VARCHAR(255), UNIQUE), `expires_at`, `used` (BOOLEAN DEFAULT FALSE).
12. **`addresses`**:
    - `id` (BIGINT, PK), `user_id` (BIGINT, FK → users.id ON DELETE CASCADE), address details.
13. **`flyway_schema_history`**:
    - Flyway metadata table tracking version migrations.

---

## 4. Business Rules — As Implemented in Code

1. **Order Lifecycle & State Machine**:
   - Allowed immediate forward sequence:
     `PENDING` → `CONFIRMED` → `PROCESSING` → `READY_FOR_PICKUP` → `SHIPPED` → `DELIVERED`
   - Cancellation: `CANCELLED` is currently accepted in `OrderStatus.java` from all 5 active pre-delivery states (`PENDING`, `CONFIRMED`, `PROCESSING`, `READY_FOR_PICKUP`, `SHIPPED`).
   - Terminal states: `DELIVERED` and `CANCELLED` are terminal. Any status change attempted on a terminal order is rejected with HTTP 400 Bad Request.
   - Backward transitions: Strictly rejected with HTTP 400 Bad Request.
   - Skipping stages: Strictly rejected with HTTP 400 Bad Request.
   - Concurrency: `findByIdWithLock(orderId)` applies `@Lock(LockModeType.PESSIMISTIC_WRITE)` (`SELECT ... FOR UPDATE`) in MySQL.
2. **Inventory & Stock Timing**:
   - Stock is verified and deducted **at Order Creation time** (`OrderService.createOrder()`) inside the active transaction. If `stock_quantity` reaches 0, `in_stock` is updated to `false`.
   - *Current Implementation Note:* When an order is cancelled, stock is currently **NOT** restored back to the product.
3. **Product Enquiry Flow**:
   - Lifecycle: Customer submits (`NEW`) → Admin replies (`REPLIED`) → Customer follow-up (`AWAITING_ADMIN`) → Admin can close or reply (`CLOSED` / `REPLIED`).
   - Customer can only view and message their own enquiries (`AccessDeniedException` → HTTP 403).
   - Admin can view all enquiries and reply to customer threads.
4. **Password Policy**:
   - Backend validation: `@Size(min = 6)` on password fields in DTO. Passwords stored as BCrypt hashes.
   - Frontend validation: Visual score calculating length, numbers, uppercase, lowercase, and special characters. Backend does not reject passwords lacking uppercase/special characters as long as length is >= 6.
5. **File Uploads**:
   - Currently, there is **no multipart file upload API** or local storage handler. Image inputs in product/category forms accept static/web URL strings (`/images/...` or HTTPS links).
6. **Admin Provisioning**:
   - `AdminBootstrapService` seeds exactly 1 admin at startup reading `PUGAZH_ADMIN_INITIAL_PASSWORD` environment variable (fallback: `VasanthAdmin@2026`).
   - Public signup explicitly forces `Role.MEMBER`.
   - MySQL virtual column `uq_single_admin` prevents a second admin from being created even via direct SQL insertion.

---

## 5. Environment & Service Integration Status

| Service / Resource | Status | Implementation Details / Gaps |
|---|---|---|
| **Production Database** | Configured | `jdbc:mysql://localhost:3306/pugazhtex_db` (Flyway v2 schema) |
| **Test Database** | **MISSING** | Needs dedicated isolated schema `pugazhtex_test` with hard production guard aborting on `pugazhtex_db` |
| **Docker / Testcontainers** | **OFFLINE** | Docker CLI is installed, but Docker Desktop daemon is stopped (`//./pipe/dockerDesktopLinuxEngine` not accessible). Dedicated local MySQL schema `pugazhtex_test` should be utilized for test runs |
| **Staging URL** | Not configured | Staging runs locally on `http://localhost:8080` (API) and `http://localhost:5173` (Vite SPA) |
| **SMS / Mobile Notification** | Simulated | `app.notification.sms-provider=SYSTEM_SIMULATED`. Real delivery tests remain `BLOCKED` until SMS gateway API key is provided |
| **Email Service** | **MISSING** | `JavaMailSender` not in `pom.xml`. Password reset tokens are generated in DB, but no email dispatch occurs |
| **Razorpay Integration** | Simulated / Planned | Storefront checkout currently operates in showroom pickup / cash on delivery mode |

---

## 6. Draft Test Catalog Structure (`qa/test-catalog.yaml`)

We have categorized **122 comprehensive test specifications** across the required priorities:

- **P0 (Security, Access, Money - 48 Tests)**:
  - `AUTH`: 16 tests (`AUTH-001` to `AUTH-016`) covering registration, login, JWT validation, expiration, password reset, lockout.
  - `AUTHZ`: 14 tests (`AUTHZ-001` to `AUTHZ-014`) covering endpoint access matrix across Visitor, Member A, Member B, and Admin, including IDOR on orders, cart, enquiries.
  - `SEC`: 10 tests (`SEC-001` to `SEC-010`) covering SQLi, XSS, headers, secrets scan, dependency audit, ZAP baseline.
  - `ORD`: 8 tests (`ORD-001` to `ORD-008`) covering transactional order creation, price verification from DB, double submit prevention, and strict status progression matrix.
- **P1 (Core Business Flows - 44 Tests)**:
  - `PROD`: 10 tests (`PROD-001` to `PROD-010`) covering catalog browsing, filters, admin CRUD, out-of-stock behavior.
  - `FILE`: 6 tests (`FILE-001` to `FILE-006`) covering upload validation, MIME check, extension mismatch.
  - `CART`: 6 tests (`CART-001` to `CART-006`) covering add, remove, update qty, stock limit enforcement, price recalculation.
  - `WISH`: 4 tests (`WISH-001` to `WISH-004`) covering wishlist add, check, remove, cross-user privacy.
  - `ENQ`: 8 tests (`ENQ-001` to `ENQ-008`) covering enquiry submission, threading, admin replies, status updates, cross-member isolation.
  - `DASH`: 4 tests (`DASH-001` to `DASH-004`) covering SQL COUNT match against stats, recent orders/enquiries.
  - `DB`: 4 tests (`DB-001` to `DB-004`) covering constraints, FK cascades, restart persistence, Flyway migrations.
  - `NOTIF`: 2 tests (`NOTIF-001` to `NOTIF-002`) covering post-commit trigger, simulated SMS.
- **P2 (UI, Responsiveness, Accessibility, Performance, Resilience - 30 Tests)**:
  - `UI`: 8 tests (`UI-001` to `UI-008`) covering route rendering, responsive checks across 7 viewports (320, 375, 425, 768, 1024, 1366, 1920), visual palette checklist.
  - `A11Y`: 6 tests (`A11Y-001` to `A11Y-006`) covering axe-core scans, keyboard walkthrough, contrast, focus traps.
  - `PERF`: 6 tests (`PERF-001` to `PERF-006`) covering load times, API response p50/p95/p99, query efficiency.
  - `ERR`: 5 tests (`ERR-001` to `ERR-005`) covering offline handling, backend outage, malformed JSON, 404s.
  - `API`: 5 tests (`API-001` to `API-005`) covering contract sweeps, status codes, payload schemas.

---

## 7. Spec Conflicts & Open Questions for User Decision

Please review and confirm the following 5 open questions before we begin Phase 1:

1. **Order Cancellation Lifecycle**:
   - *Current Implementation:* `CANCELLED` is allowed from all 5 active pre-delivery states (`PENDING`, `CONFIRMED`, `PROCESSING`, `READY_FOR_PICKUP`, `SHIPPED`).
   - *Question:* Should cancellation remain permissible from all 5 states, or should an order in `SHIPPED` status be prohibited from direct cancellation?
2. **Stock Restocking on Cancellation**:
   - *Current Implementation:* Stock is decremented at order creation, but `updateOrderStatus` does not increment stock when status changes to `CANCELLED`.
   - *Question:* When an order transitions to `CANCELLED`, should the backend automatically restock the products?
3. **Invalid ID HTTP Status Code (404 vs 400)**:
   - *Current Implementation:* Requesting non-existent products (`GET /api/products/{id}`) or categories throws `IllegalArgumentException`, which `GlobalExceptionHandler` converts to `HTTP 400 Bad Request`.
   - *Spec Requirement:* The prompt specifies *"a valid ID loads; an invalid ID gives a clean 404"*.
   - *Action:* Confirm if `GlobalExceptionHandler` should return `404 Not Found` for resource lookup failures (e.g., `ProductNotFoundException` / `ResourceNotFoundException`).
4. **File Upload Handling**:
   - *Current Implementation:* There is no `MultipartFile` endpoint; product images are stored as URL strings.
   - *Action:* In Phase 2, should `FILE-001` through `FILE-006` tests be marked `BLOCKED` (with explanation: "No multipart upload endpoint exists; image URLs are currently configured as strings"), or would you like us to propose and implement a secure file upload controller in Phase 5?
5. **Test Database Choice**:
   - *Condition:* Docker Desktop is installed on your Windows machine, but its engine is currently stopped.
   - *Proposed Approach:* Run tests against a dedicated, isolated MySQL schema `pugazhtex_test` on `localhost:3306` with a hard production guard verifying `datasource.url != pugazhtex_db` and `profile != prod`. Confirm if this isolated schema approach is approved.

---

**Next Step:** Awaiting your confirmation on the open questions above to proceed with **Phase 1: Infrastructure**.
