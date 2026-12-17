package com.paylink.notifications.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.LocalDateTime;

/**
 * One message to one customer on one channel.
 * Business rule (brief 2.6): a failed message is retried 3 times, then marked undelivered.
 * So a message gets at most 4 attempts: the first try plus 3 retries.
 */
@Entity
@Table(name = "notifications")
public class Notification {

    /** Retries after the first attempt (brief 2.6). */
    public static final int MAX_RETRIES = 3;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "payment_id", nullable = false, updatable = false)
    private Long paymentId;

    @Column(name = "user_id", nullable = false, updatable = false)
    private Long userId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10, updatable = false)
    private NotificationChannel channel;

    @Column(name = "template_code", nullable = false, length = 40, updatable = false)
    private String templateCode;

    @Column(nullable = false, columnDefinition = "TEXT", updatable = false)
    private String message;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 15)
    private NotificationStatus status;

    @Column(nullable = false)
    private int attempts;

    @Column(name = "last_error", columnDefinition = "TEXT")
    private String lastError;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    protected Notification() {
        // for JPA
    }

    public Notification(Long paymentId, Long userId, NotificationChannel channel,
                        String templateCode, String message) {
        this.paymentId = paymentId;
        this.userId = userId;
        this.channel = channel;
        this.templateCode = templateCode;
        this.message = message;
        this.status = NotificationStatus.PENDING;
        this.attempts = 0;
        this.createdAt = LocalDateTime.now();
    }

    /** The provider accepted the message. */
    public void markSent() {
        checkPending();
        attempts++;
        status = NotificationStatus.SENT;
        lastError = null;
    }

    /** The provider failed. After the first try and 3 retries the message is undelivered. */
    public void recordFailure(String error) {
        checkPending();
        attempts++;
        lastError = error;
        if (attempts > MAX_RETRIES) {
            status = NotificationStatus.UNDELIVERED;
        }
    }

    public boolean isPending() {
        return status == NotificationStatus.PENDING;
    }

    private void checkPending() {
        if (!isPending()) {
            throw new IllegalStateException("Notification is already " + status);
        }
    }

    public Long getId() {
        return id;
    }

    public Long getPaymentId() {
        return paymentId;
    }

    public Long getUserId() {
        return userId;
    }

    public NotificationChannel getChannel() {
        return channel;
    }

    public String getTemplateCode() {
        return templateCode;
    }

    public String getMessage() {
        return message;
    }

    public NotificationStatus getStatus() {
        return status;
    }

    public int getAttempts() {
        return attempts;
    }

    public String getLastError() {
        return lastError;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}
