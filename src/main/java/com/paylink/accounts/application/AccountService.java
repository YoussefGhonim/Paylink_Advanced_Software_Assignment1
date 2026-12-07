package com.paylink.accounts.application;

import com.paylink.accounts.domain.UserAccount;
import com.paylink.accounts.domain.Wallet;
import com.paylink.accounts.infrastructure.UserAccountRepository;
import com.paylink.accounts.infrastructure.WalletRepository;
import com.paylink.audit.application.AuditService;
import com.paylink.accounts.domain.VerificationLevel;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;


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

    private void validateUniqueCustomer(
            String phone, String nationalId) {

        if (userRepository.existsByPhone(phone)) {
            throw new IllegalArgumentException(
                    "Phone number already registered");
        }

        if (userRepository.existsByNationalId(nationalId)) {
            throw new IllegalArgumentException(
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
public UserAccount verifyCustomer(
        Long customerId, Long adminId) {

    UserAccount customer = findCustomer(customerId);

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
}
