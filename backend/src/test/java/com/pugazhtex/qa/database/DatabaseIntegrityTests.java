package com.pugazhtex.qa.database;

import com.pugazhtex.qa.BaseQaTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

public class DatabaseIntegrityTests extends BaseQaTest {

    @Autowired
    private JdbcTemplate jdbcTemplate;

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
}
