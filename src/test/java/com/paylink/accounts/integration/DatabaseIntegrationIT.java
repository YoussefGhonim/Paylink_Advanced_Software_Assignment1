package com.paylink.accounts.integration;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@ActiveProfiles("integration")
class DatabaseIntegrationIT {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void shouldConnectToPostgreSQL() {

        Integer result = jdbcTemplate.queryForObject(
                "SELECT 1",
                Integer.class
        );

        assertEquals(1, result);
    }

    @Test
    void shouldUseDedicatedTestDatabase() {

        String databaseName = jdbcTemplate.queryForObject(
                "SELECT current_database()",
                String.class
        );

        assertEquals("paylink_test", databaseName);
    }

    @Test
    void shouldCreateRequiredTables() {

        assertTrue(tableExists("users"));
        assertTrue(tableExists("wallets"));
        assertTrue(tableExists("wallet_holds"));
        assertTrue(tableExists("ledger_entries"));
        assertTrue(tableExists("audit_logs"));
    }

   @Test
void shouldApplyAllDatabaseMigrations() {

    Integer migrationCount = jdbcTemplate.queryForObject(
            """
            SELECT COUNT(*)
            FROM flyway_schema_history
            WHERE success = true
           AND version IN ('1', '2', '3', '4', '5', '6')
            """,
            Integer.class
    );

    assertEquals(6, migrationCount);
}
@Test
void shouldCreateSuspensionColumn() {

    Boolean exists = jdbcTemplate.queryForObject(
            """
            SELECT EXISTS (
                SELECT 1
                FROM information_schema.columns
                WHERE table_schema = 'public'
                AND table_name = 'users'
                AND column_name = 'suspended_until'
            )
            """,
            Boolean.class
    );

    assertTrue(Boolean.TRUE.equals(exists));
}
@Test
void shouldCreateExactlyOnePlatformAccount() {

    Integer count = jdbcTemplate.queryForObject(
            """
            SELECT COUNT(*)
            FROM users
            WHERE is_platform_account = TRUE
            """,
            Integer.class
    );

    assertEquals(1, count);
}@Test
void shouldCreateBlockedFinancePlatformAccount() {

    Integer count = jdbcTemplate.queryForObject(
            """
            SELECT COUNT(*)
            FROM users
            WHERE is_platform_account = TRUE
            AND role = 'FINANCE'
            AND status = 'BLOCKED'
            """,
            Integer.class
    );

    assertEquals(1, count);
}@Test
void shouldCreatePlatformWallet() {

    Integer count = jdbcTemplate.queryForObject(
            """
            SELECT COUNT(*)
            FROM wallets w
            JOIN users u ON w.user_id = u.id
            WHERE u.is_platform_account = TRUE
            AND w.currency = 'EGP'
            """,
            Integer.class
    );

    assertEquals(1, count);
}
    private boolean tableExists(String tableName) {

        Boolean exists = jdbcTemplate.queryForObject(
                """
                SELECT EXISTS (
                    SELECT 1
                    FROM information_schema.tables
                    WHERE table_schema = 'public'
                    AND table_name = ?
                )
                """,
                Boolean.class,
                tableName
        );

        return Boolean.TRUE.equals(exists);
    }
}
