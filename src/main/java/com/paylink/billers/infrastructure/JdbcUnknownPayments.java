package com.paylink.billers.infrastructure;

import com.paylink.billers.application.UnknownPayment;
import com.paylink.billers.application.UnknownPayments;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Reads and writes the retry columns of Member 2's payments table
 * (retry_count, next_retry_at, from the Phase 1 ERD) with plain SQL, so
 * Member 2's Payment class does not change. Every write checks and raises
 * the version, like JPA's @Version, so it never overwrites a newer change.
 */
@Component
public class JdbcUnknownPayments implements UnknownPayments {

    private final JdbcTemplate jdbc;

    public JdbcUnknownPayments(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public List<UnknownPayment> dueForRetry(LocalDateTime now, LocalDateTime firstDueBefore, int maxAttempts) {

        return jdbc.query("""
                SELECT id, reference, service_id, retry_count, version
                FROM payments
                WHERE status = 'UNKNOWN'
                  AND retry_count < ?
                  AND (next_retry_at <= ? OR (next_retry_at IS NULL AND updated_at <= ?))
                ORDER BY id
                """,
                (row, number) -> new UnknownPayment(
                        row.getLong("id"),
                        row.getString("reference"),
                        row.getLong("service_id"),
                        row.getInt("retry_count"),
                        row.getLong("version")),
                maxAttempts, Timestamp.valueOf(now), Timestamp.valueOf(firstDueBefore));
    }

    @Override
    public boolean recordAttempt(UnknownPayment payment, int attempts, LocalDateTime nextRetryAt) {

        int changed = jdbc.update("""
                UPDATE payments
                SET retry_count = ?, next_retry_at = ?, version = version + 1
                WHERE id = ? AND version = ? AND status = 'UNKNOWN'
                """,
                attempts,
                nextRetryAt == null ? null : Timestamp.valueOf(nextRetryAt),
                payment.id(),
                payment.version());

        return changed == 1;
    }
}
