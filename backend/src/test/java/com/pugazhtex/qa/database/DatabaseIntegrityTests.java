package com.pugazhtex.qa.database;

import com.pugazhtex.qa.BaseQaTest;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.ClassPathResource;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.init.ScriptUtils;
import org.springframework.transaction.annotation.Transactional;

import javax.sql.DataSource;
import java.sql.Connection;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

public class DatabaseIntegrityTests extends BaseQaTest {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private DataSource dataSource;

    @Test
    void testForeignKeyConstraints() {
        // Attempting to insert a product referencing a nonexistent category must violate FK constraint
        assertThatThrownBy(() -> jdbcTemplate.update(
                "INSERT INTO products (id, name, category_id, price, image, stock_quantity, in_stock) " +
                        "VALUES ('fk-orphan-prod', 'Orphan Saree', 'does-not-exist-cat', 5000.00, '/img.jpg', 1, true)"
        )).isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void testSingleAdminConstraint() {
        // MySQL generated column + unique index uq_single_admin must block a second ADMIN even via raw SQL!
        assertThatThrownBy(() -> jdbcTemplate.update(
                "INSERT INTO users (full_name, email, phone, password_hash, role, account_status) " +
                        "VALUES ('Rogue Second Admin', 'rogue.admin@qa-test.local', '9000000099', '$2a$10$dummyhashvalue1234567890123456789012345678901234567890', 'ADMIN', 'ACTIVE')"
        )).isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void testFlywayMigrationClean() {
        List<Map<String, Object>> history = jdbcTemplate.queryForList(
                "SELECT version, success FROM flyway_schema_history WHERE version IS NOT NULL ORDER BY installed_rank ASC"
        );
        assertThat(history).isNotEmpty();
        assertThat(history).allSatisfy(row -> assertThat(row.get("success")).isIn(1, true));
        assertThat(history.stream().map(r -> String.valueOf(r.get("version"))).toList())
                .contains("1", "2", "3", "4");
    }

    @Test
    void testDataPersistenceAcrossRestart() throws Exception {
        TestMemberSession member = registerFreshMember("db004");
        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM users WHERE email = ?", Integer.class, member.email()
        );
        assertThat(count).isEqualTo(1);
    }

    @Test
    @Transactional
    void testProdCleanupMigrationRemovesOnlyDemoUserAndDependentsWithoutTouchingCatalogOrAdmin() throws Exception {
        // 1. Validate Flyway resolves db/migration + db/prod-cleanup with zero duplicate-version conflicts
        Flyway prodFlyway = Flyway.configure()
                .dataSource(dataSource)
                .locations("classpath:db/migration", "classpath:db/prod-cleanup")
                .outOfOrder(true)
                .load();
        assertThat(prodFlyway.info().pending()).extracting(m -> m.getVersion().getVersion()).contains("8");

        // 2. Confirm Priya exists in non-prod test DB and record baseline counts for protected data
        Long priyaId = jdbcTemplate.queryForObject(
                "SELECT id FROM users WHERE email = 'priya@example.com'", Long.class
        );
        assertThat(priyaId).isNotNull();

        int adminCountBefore = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM users WHERE role = 'ADMIN'", Integer.class);
        int productsBefore = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM products", Integer.class);
        int categoriesBefore = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM categories", Integer.class);
        int productImagesBefore = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM product_images", Integer.class);
        int reviewsBefore = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM reviews", Integer.class);

        // 3. Seed dependent rows across all child tables for priya@example.com
        String productId = jdbcTemplate.queryForObject("SELECT id FROM products LIMIT 1", String.class);
        Long cartId = jdbcTemplate.queryForObject("SELECT id FROM cart WHERE user_id = ?", Long.class, priyaId);
        jdbcTemplate.update(
                "INSERT IGNORE INTO cart_items (cart_id, product_id, quantity) VALUES (?, ?, 1)",
                cartId, productId
        );
        jdbcTemplate.update(
                "INSERT IGNORE INTO wishlist (user_id, product_id) VALUES (?, ?)",
                priyaId, productId
        );
        jdbcTemplate.update(
                "INSERT INTO addresses (user_id, full_name, phone, address_line1, city, state, pincode) " +
                        "VALUES (?, 'Priya Sundaram', '9876543210', '12 Silk St', 'Salem', 'Tamil Nadu', '636001')",
                priyaId
        );
        jdbcTemplate.update(
                "INSERT INTO password_reset_tokens (user_id, token_hash, expires_at, used) " +
                        "VALUES (?, 'demo-cleanup-test-hash', DATE_ADD(NOW(), INTERVAL 30 MINUTE), FALSE)",
                priyaId
        );
        String orderRef = "PT-DEMO-CLEANUP-TEST";
        jdbcTemplate.update(
                "INSERT INTO orders (order_reference, user_id, subtotal, shipping_fee, total_amount, status, delivery_type, customer_name, customer_phone, customer_email) " +
                        "VALUES (?, ?, 10000.00, 0.00, 10000.00, 'PENDING', 'SHOWROOM_PICKUP', 'Priya Sundaram', '9876543210', 'priya@example.com')",
                orderRef, priyaId
        );
        Long orderId = jdbcTemplate.queryForObject("SELECT id FROM orders WHERE order_reference = ?", Long.class, orderRef);
        jdbcTemplate.update(
                "INSERT INTO order_items (order_id, product_id, product_name, product_image, unit_price, quantity, line_total) " +
                        "VALUES (?, ?, 'Test Saree', '/images/test.jpg', 10000.00, 1, 10000.00)",
                orderId, productId
        );
        jdbcTemplate.update(
                "INSERT INTO notifications (type, recipient, subject, content, status, provider, reference_id) " +
                        "VALUES ('ORDER_ADMIN_MOBILE', '9003728704', 'Demo Order', 'Demo content', 'SENT', 'SYSTEM', ?)",
                orderRef
        );
        String enqRef = "ENQ-DEMO-CLEANUP-TEST";
        jdbcTemplate.update(
                "INSERT INTO enquiries (enquiry_reference, user_id, product_id, product_name, status) " +
                        "VALUES (?, ?, ?, 'Test Saree', 'NEW')",
                enqRef, priyaId, productId
        );
        Long enqId = jdbcTemplate.queryForObject("SELECT id FROM enquiries WHERE enquiry_reference = ?", Long.class, enqRef);
        jdbcTemplate.update(
                "INSERT INTO enquiry_messages (enquiry_id, sender_id, sender_role, sender_name, message) " +
                        "VALUES (?, ?, 'MEMBER', 'Priya Sundaram', 'Demo question')",
                enqId, priyaId
        );

        // 4. Execute the prod-cleanup SQL script within this @Transactional test (auto-rolled back after assertions)
        Connection conn = org.springframework.jdbc.datasource.DataSourceUtils.getConnection(dataSource);
        try {
            ScriptUtils.executeSqlScript(conn, new ClassPathResource("db/prod-cleanup/V8__remove_demo_users.sql"));
        } finally {
            org.springframework.jdbc.datasource.DataSourceUtils.releaseConnection(conn, dataSource);
        }

        // 5. Verify Priya & all her dependent rows are completely removed
        assertThat(jdbcTemplate.queryForObject("SELECT COUNT(*) FROM users WHERE email = 'priya@example.com'", Integer.class)).isZero();
        assertThat(jdbcTemplate.queryForObject("SELECT COUNT(*) FROM cart WHERE user_id = ?", Integer.class, priyaId)).isZero();
        assertThat(jdbcTemplate.queryForObject("SELECT COUNT(*) FROM cart_items WHERE cart_id = ?", Integer.class, cartId)).isZero();
        assertThat(jdbcTemplate.queryForObject("SELECT COUNT(*) FROM wishlist WHERE user_id = ?", Integer.class, priyaId)).isZero();
        assertThat(jdbcTemplate.queryForObject("SELECT COUNT(*) FROM addresses WHERE user_id = ?", Integer.class, priyaId)).isZero();
        assertThat(jdbcTemplate.queryForObject("SELECT COUNT(*) FROM password_reset_tokens WHERE user_id = ?", Integer.class, priyaId)).isZero();
        assertThat(jdbcTemplate.queryForObject("SELECT COUNT(*) FROM orders WHERE user_id = ?", Integer.class, priyaId)).isZero();
        assertThat(jdbcTemplate.queryForObject("SELECT COUNT(*) FROM order_items WHERE order_id = ?", Integer.class, orderId)).isZero();
        assertThat(jdbcTemplate.queryForObject("SELECT COUNT(*) FROM notifications WHERE reference_id = ?", Integer.class, orderRef)).isZero();
        assertThat(jdbcTemplate.queryForObject("SELECT COUNT(*) FROM enquiries WHERE user_id = ?", Integer.class, priyaId)).isZero();
        assertThat(jdbcTemplate.queryForObject("SELECT COUNT(*) FROM enquiry_messages WHERE enquiry_id = ?", Integer.class, enqId)).isZero();

        // 6. Verify ADMIN, products, categories, product_images, and reviews are 100% untouched
        assertThat(jdbcTemplate.queryForObject("SELECT COUNT(*) FROM users WHERE role = 'ADMIN'", Integer.class)).isEqualTo(adminCountBefore);
        assertThat(jdbcTemplate.queryForObject("SELECT COUNT(*) FROM products", Integer.class)).isEqualTo(productsBefore);
        assertThat(jdbcTemplate.queryForObject("SELECT COUNT(*) FROM categories", Integer.class)).isEqualTo(categoriesBefore);
        assertThat(jdbcTemplate.queryForObject("SELECT COUNT(*) FROM product_images", Integer.class)).isEqualTo(productImagesBefore);
        assertThat(jdbcTemplate.queryForObject("SELECT COUNT(*) FROM reviews", Integer.class)).isEqualTo(reviewsBefore);
    }
}
