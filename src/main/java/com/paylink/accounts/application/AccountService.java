package com.paylink.accounts.application;

import com.paylink.accounts.domain.UserAccount;
import com.paylink.accounts.domain.Wallet;
import com.paylink.accounts.infrastructure.UserAccountRepository;
import com.paylink.accounts.infrastructure.WalletRepository;
import com.paylink.audit.application.AuditService;
import com.paylink.accounts.domain.VerificationLevel;
import com.paylink.accounts.domain.AccountStatus;
import com.paylink.accounts.domain.Role;


import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.access.AccessDeniedException;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;


@Service
public class AccountService {

    private final UserAccountRepository userRepository;
    private final WalletRepository walletRepository;
    private final AuditService auditService;

    private final BCryptPasswordEncoder passwordEncoder =
            new BCryptPasswordEncoder();

    public AccountService(
            UserAccountRepository userRepository,
            WalletRepository walletRepository,
            AuditService auditService) {

        this.userRepository = userRepository;
        this.walletRepository = walletRepository;
        this.auditService = auditService;
    }

   @Transactional
public UserAccount registerCustomer(
        String fullName,
        String phone,
        String nationalId,
        String password) {

    validateUniqueCustomer(phone, nationalId);

    validatePassword(password);

    String passwordHash = passwordEncoder.encode(password);

    UserAccount customer = new UserAccount(
            fullName,
            phone,
            nationalId,
            passwordHash
    );

    customer = userRepository.save(customer);

    createWallet(customer);

    auditRegistration(customer);

    return customer;
}
@PersistenceContext
private EntityManager entityManager;
    private void validateUniqueCustomer(String phone, String nationalId) {

    if (userRepository.existsByPhone(phone)) {
        throw new DuplicateAccountException(
                "Phone number already registered");
    }

    if (userRepository.existsByNationalId(nationalId)) {
        throw new DuplicateAccountException(
                "National ID already registered");
    }
}
    private void createWallet(UserAccount customer) {

        Wallet wallet = new Wallet(customer);

        walletRepository.save(wallet);
    }

    private void auditRegistration(UserAccount customer) {

        auditService.recordAction(
                customer.getId(),
                "REGISTER_CUSTOMER",
                "USER",
                customer.getId(),
                "New customer registration",
                null,
                "{\"verificationLevel\":\"BASIC\",\"status\":\"ACTIVE\"}"
        );
    }

@Transactional
 public UserAccount verifyCustomer(Long customerId, Long adminId) {

    validateAdminActor(adminId);

    UserAccount customer =
        findCustomerForStatusChange(customerId);

    if (customer.getRole() != Role.CUSTOMER) {
        throw new IllegalArgumentException(
                "Account is not a customer account");
    }

    if (customer.isBlocked()) {
        throw new IllegalStateException(
                "Blocked customers cannot be verified");
    }

    if (customer.getVerificationLevel()
            == VerificationLevel.VERIFIED) {

        return customer;
    }

    customer.verify();

    userRepository.save(customer);

    auditVerification(customerId, adminId);

    return customer;
}
private void validateAdminActor(Long adminId) {

    if (adminId == null) {
        throw new AccessDeniedException(
                "Administrator ID is required");
    }

    UserAccount admin = userRepository.findById(adminId)
            .orElseThrow(() -> new AccessDeniedException(
                    "Administrator not found"));

    if (admin.getRole() != Role.ADMIN) {

        throw new AccessDeniedException(
                "Only administrators can verify customers");
    }

    if (admin.isBlocked()) {

        throw new AccessDeniedException(
                "Blocked administrators cannot verify customers");
    }
}
private UserAccount findCustomer(Long customerId) {

    return userRepository.findById(customerId)
            .orElseThrow(() -> new IllegalArgumentException(
                    "Customer not found"));
}

private void auditVerification(
        Long customerId, Long adminId) {

    auditService.recordAction(
            adminId,
            "VERIFY_CUSTOMER",
            "USER",
            customerId,
            "Customer identity verified",
            "{\"verificationLevel\":\"BASIC\"}",
            "{\"verificationLevel\":\"VERIFIED\"}"
    );
}
@Transactional
public UserAccount blockCustomer(
        Long customerId,
        Long supportId,
        String reason) {

    validateSupportActor(supportId);

    validateActionReason(reason);

    UserAccount customer =
            findCustomerForStatusChange(customerId);

    if (customer.isBlocked()) {
    return customer;
}

    String oldValue = accountStatusJson(customer);

    customer.block();

    userRepository.save(customer);

    auditService.recordAction(
            supportId,
            "BLOCK_CUSTOMER",
            "USER",
            customerId,
            reason,
            oldValue,
            accountStatusJson(customer)
    );

    return customer;
}
@Transactional
public UserAccount unblockCustomer(
        Long customerId,
        Long supportId,
        String reason) {

    validateSupportActor(supportId);

    validateActionReason(reason);

    UserAccount customer =
            findCustomerForStatusChange(customerId);

    if (customer.getStatus() == AccountStatus.ACTIVE) {
        return customer;
    }

    String oldValue = accountStatusJson(customer);

    customer.unblock();

    userRepository.save(customer);

    auditService.recordAction(
            supportId,
            "UNBLOCK_CUSTOMER",
            "USER",
            customerId,
            reason,
            oldValue,
            accountStatusJson(customer)
    );

    return customer;
}
@Transactional
public UserAccount suspendCustomer(
        Long customerId,
        LocalDateTime until,
        String reason) {

    validateActionReason(reason);

    if (until == null
            || !until.isAfter(LocalDateTime.now())) {

        throw new IllegalArgumentException(
                "Suspension expiration must be in the future");
    }

    UserAccount customer =
            findCustomerForStatusChange(customerId);

    LocalDateTime currentSuspension =
            customer.getSuspendedUntil();

    if (currentSuspension != null
            && !until.isAfter(currentSuspension)) {

        return customer;
    }

    String oldValue = accountStatusJson(customer);

    customer.suspendUntil(until);

    userRepository.save(customer);

    auditService.recordAction(
            null,
            "SUSPEND_CUSTOMER",
            "USER",
            customerId,
            reason,
            oldValue,
            accountStatusJson(customer)
    );

    return customer;
}
private void validateSupportActor(Long supportId) {

    UserAccount support = userRepository
            .findById(supportId)
            .orElseThrow(() -> new IllegalArgumentException(
                    "Support employee not found"));

    if (support.getRole() != Role.SUPPORT) {
        throw new IllegalStateException(
                "Only support employees can perform this action");
    }

    if (support.isBlocked()) {
        throw new IllegalStateException(
                "Blocked employees cannot perform this action");
    }
}
private UserAccount findCustomerForStatusChange(
        Long customerId) {

    Wallet wallet = walletRepository
            .findByUserId(customerId)
            .orElseThrow(() -> new IllegalArgumentException(
                    "Customer wallet not found"));

    Wallet lockedWallet = walletRepository
            .findByIdForUpdate(wallet.getId())
            .orElseThrow(() -> new IllegalArgumentException(
                    "Wallet not found"));

    UserAccount customer = lockedWallet.getUser();

    entityManager.refresh(customer);

    if (customer.getRole() != Role.CUSTOMER) {
        throw new IllegalArgumentException(
                "Account is not a customer account");
    }

    return customer;
}
private void validateActionReason(String reason) {

    if (reason == null || reason.isBlank()) {
        throw new IllegalArgumentException(
                "Action reason is required");
    }
}
private String accountStatusJson(UserAccount customer) {

    String suspendedUntil =
            customer.getSuspendedUntil() == null
                    ? "null"
                    : "\"" + customer.getSuspendedUntil() + "\"";

    return "{\"status\":\""
            + customer.getStatus().name()
            + "\",\"suspendedUntil\":"
            + suspendedUntil + "}";
}
private void validatePassword(String password) {

    if (password == null
            || password.isBlank()
            || password.length() < 8) {

        throw new IllegalArgumentException(
                "Password must contain at least 8 characters");
    }

    if (password.getBytes(StandardCharsets.UTF_8).length > 72) {

        throw new IllegalArgumentException(
                "Password exceeds the supported length");
    }
}
}
