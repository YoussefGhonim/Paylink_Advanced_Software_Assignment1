package com.paylink.accounts.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Enumerated;
import jakarta.persistence.EnumType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDateTime;

@Entity
@Table(name = "users")
public class UserAccount {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "full_name", nullable = false, length = 150)
    private String fullName;

    @Column(nullable = false, unique = true, length = 20)
    private String phone;

    @Column(name = "national_id", nullable = false,
            unique = true, length = 14)
    private String nationalId;

    @Column(name = "password_hash", nullable = false)
    private String passwordHash;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Role role;

    @Enumerated(EnumType.STRING)
    @Column(name = "verification_level", nullable = false, length = 20)
    private VerificationLevel verificationLevel;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private AccountStatus status;

    @Column(name = "blocked_until")
    private LocalDateTime blockedUntil;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    protected UserAccount() {
    }

    public UserAccount(String fullName, String phone,
                       String nationalId, String passwordHash) {
        this.fullName = fullName;
        this.phone = phone;
        this.nationalId = nationalId;
        this.passwordHash = passwordHash;
        this.role = Role.CUSTOMER;
        this.verificationLevel = VerificationLevel.BASIC;
        this.status = AccountStatus.ACTIVE;
        this.createdAt = LocalDateTime.now();
    }

    public Long getId() {
        return id;
    }

    public String getFullName() {
        return fullName;
    }

    public String getPhone() {
        return phone;
    }

    public String getNationalId() {
        return nationalId;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public Role getRole() {
        return role;
    }

    public VerificationLevel getVerificationLevel() {
        return verificationLevel;
    }

    public AccountStatus getStatus() {
        return status;
    }

    public LocalDateTime getBlockedUntil() {
        return blockedUntil;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void verify() {
        this.verificationLevel = VerificationLevel.VERIFIED;
    }

    public void block() {
        this.status = AccountStatus.BLOCKED;
        this.blockedUntil = null;
    }

    public void blockUntil(LocalDateTime until) {
        this.status = AccountStatus.BLOCKED;
        this.blockedUntil = until;
    }

    public void unblock() {
        this.status = AccountStatus.ACTIVE;
        this.blockedUntil = null;
    }

    public boolean isBlocked() {
        return status == AccountStatus.BLOCKED
                && (blockedUntil == null
                || blockedUntil.isAfter(LocalDateTime.now()));
    }
}
