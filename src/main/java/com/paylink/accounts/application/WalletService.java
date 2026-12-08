package com.paylink.accounts.application;

import com.paylink.accounts.domain.LedgerEntry;
import com.paylink.accounts.domain.LedgerEntryType;
import com.paylink.accounts.domain.BalanceBucket;
import com.paylink.accounts.domain.Wallet;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import com.paylink.accounts.domain.UserAccount;

import com.paylink.accounts.infrastructure.WalletRepository;
import com.paylink.accounts.infrastructure.LedgerEntryRepository;
import com.paylink.accounts.infrastructure.WalletHoldRepository;
import com.paylink.audit.application.AuditService;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

import com.paylink.accounts.domain.WalletHold;
import com.paylink.accounts.domain.HoldStatus;
import java.util.Objects;



@Service
public class WalletService {

    private final WalletRepository walletRepository;
    private final LedgerEntryRepository ledgerRepository;
    private final WalletHoldRepository holdRepository;
    private final AuditService auditService;

    public WalletService(
            WalletRepository walletRepository,
            LedgerEntryRepository ledgerRepository,
            WalletHoldRepository holdRepository,
            AuditService auditService) {

        this.walletRepository = walletRepository;
        this.ledgerRepository = ledgerRepository;
        this.holdRepository = holdRepository;
        this.auditService = auditService;
    }

    @Transactional
    public LedgerEntry topUp(
            Long walletId,
            BigDecimal amount,
            Long actorId,
            String reason) {

        amount = validateAmount(amount);

        validateReason(reason);

        Wallet wallet = getLockedWallet(walletId);

        validateWalletStatus(wallet);

        LedgerEntry entry = new LedgerEntry(
                walletId,
                null,
                null,
                LedgerEntryType.TOP_UP,
                BalanceBucket.AVAILABLE,
                amount,
                reason,
                actorId
        );

        entry = ledgerRepository.save(entry);

        recordTopUpAudit(
                walletId, amount, actorId, reason);

        return entry;
    }
@PersistenceContext
private EntityManager entityManager;

    private BigDecimal validateAmount(BigDecimal amount) {

        if (amount == null || amount.signum() <= 0) {
            throw new IllegalArgumentException(
                    "Top-up amount must be positive");
        }

        try {
            amount = amount.setScale(
                    2, RoundingMode.UNNECESSARY);
        } catch (ArithmeticException e) {
            throw new IllegalArgumentException(
                    "Amount must have at most two decimal places");
        }

        if (amount.precision() > 19) {
            throw new IllegalArgumentException(
                    "Amount exceeds supported monetary range");
        }

        return amount;
    }

    private void validateReason(String reason) {

        if (reason == null || reason.isBlank()) {
            throw new IllegalArgumentException(
                    "Top-up reason is required");
        }
    }

    private Wallet getLockedWallet(Long walletId) {

        return walletRepository
                .findByIdForUpdate(walletId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Wallet not found"));
    }

   private void validateWalletStatus(Wallet wallet) {

    UserAccount customer = wallet.getUser();

    entityManager.refresh(customer);

    if (!customer.canMakePayments()) {
        throw new IllegalStateException(
                "Blocked or suspended customers "
                        + "cannot perform this operation");
    }
}

    private void recordTopUpAudit(
            Long walletId,
            BigDecimal amount,
            Long actorId,
            String reason) {

        auditService.recordAction(
                actorId,
                "WALLET_TOP_UP",
                "WALLET",
                walletId,
                reason,
                null,
                "{\"amount\":" + amount.toPlainString()
                        + ",\"bucket\":\"AVAILABLE\"}"
        );
    }
    @Transactional
public WalletBalance getBalance(Long walletId) {

    Wallet wallet = getLockedWallet(walletId);

    BigDecimal availableBalance =
            ledgerRepository.calculateBalance(
                    walletId,
                    BalanceBucket.AVAILABLE);

    BigDecimal heldBalance =
            ledgerRepository.calculateBalance(
                    walletId,
                    BalanceBucket.HELD);

    return new WalletBalance(
            walletId,
            wallet.getCurrency(),
            availableBalance,
            heldBalance
    );
}

@Transactional(readOnly = true)
public List<LedgerEntry> getTransactionHistory(
        Long walletId) {

    if (!walletRepository.existsById(walletId)) {
        throw new IllegalArgumentException(
                "Wallet not found");
    }

    return ledgerRepository
            .findByWalletIdOrderByCreatedAtDescIdDesc(
                    walletId);
}

@Transactional
public WalletHold holdFunds(
        Long walletId,
        Long paymentId,
        BigDecimal amount,
        Long actorId) {

    amount = validateAmount(amount);

    if (paymentId == null) {
        throw new IllegalArgumentException(
                "Payment ID is required");
    }

    Wallet wallet = getLockedWallet(walletId);

    var existingHold =
            holdRepository.findByPaymentId(paymentId);

    if (existingHold.isPresent()) {

        WalletHold hold = existingHold.get();

        if (!hold.getWalletId().equals(walletId)
                || hold.getAmount().compareTo(amount) != 0) {

            throw new IllegalStateException(
                    "Payment already has a different hold");
        }

        if (hold.getStatus() != HoldStatus.ACTIVE) {
            throw new IllegalStateException(
                    "Payment hold is already closed");
        }

        return hold;
    }

    validateWalletStatus(wallet);

   BigDecimal availableBalance =
        ledgerRepository.calculateBalance(
                walletId,
                BalanceBucket.AVAILABLE);

if (availableBalance.compareTo(amount) < 0) {
    throw new InsufficientFundsException(
            "Insufficient available balance");
}

    WalletHold hold = new WalletHold(
            walletId,
            paymentId,
            amount
    );

    hold = holdRepository.save(hold);

    LedgerEntry availableEntry = new LedgerEntry(
            walletId,
            paymentId,
            hold.getId(),
            LedgerEntryType.HOLD,
            BalanceBucket.AVAILABLE,
            amount.negate(),
            "Reserve payment funds",
            actorId
    );

    LedgerEntry heldEntry = new LedgerEntry(
            walletId,
            paymentId,
            hold.getId(),
            LedgerEntryType.HOLD,
            BalanceBucket.HELD,
            amount,
            "Reserve payment funds",
            actorId
    );

    ledgerRepository.save(availableEntry);
    ledgerRepository.save(heldEntry);

    auditService.recordAction(
            actorId,
            "HOLD_FUNDS",
            "WALLET",
            walletId,
            "Reserve payment funds",
            null,
            "{\"paymentId\":" + paymentId
                    + ",\"amount\":" + amount.toPlainString()
                    + ",\"status\":\"ACTIVE\"}"
    );

    return hold;
}
@Transactional
public WalletHold captureFunds(
        Long walletId,
        Long paymentId,
        Long actorId) {

    getLockedWallet(walletId);

    WalletHold hold = findPaymentHold(
            walletId, paymentId);

    if (hold.getStatus() == HoldStatus.CAPTURED) {
        return hold;
    }

    if (hold.getStatus() != HoldStatus.ACTIVE) {
        throw new IllegalStateException(
                "Only active holds can be captured");
    }

    validateHeldBalance(walletId, hold.getAmount());

    hold.capture();

    holdRepository.save(hold);

    LedgerEntry entry = new LedgerEntry(
            walletId,
            paymentId,
            hold.getId(),
            LedgerEntryType.CAPTURE,
            BalanceBucket.HELD,
            hold.getAmount().negate(),
            "Capture payment funds",
            actorId
    );

    ledgerRepository.save(entry);

    auditService.recordAction(
            actorId,
            "CAPTURE_FUNDS",
            "WALLET",
            walletId,
            "Capture payment funds",
            "{\"status\":\"ACTIVE\"}",
            "{\"paymentId\":" + paymentId
                    + ",\"amount\":"
                    + hold.getAmount().toPlainString()
                    + ",\"status\":\"CAPTURED\"}"
    );

    return hold;
}
@Transactional
public WalletHold releaseFunds(
        Long walletId,
        Long paymentId,
        Long actorId) {

    getLockedWallet(walletId);

    WalletHold hold = findPaymentHold(
            walletId, paymentId);

    if (hold.getStatus() == HoldStatus.RELEASED) {
        return hold;
    }

    if (hold.getStatus() != HoldStatus.ACTIVE) {
        throw new IllegalStateException(
                "Only active holds can be released");
    }

    validateHeldBalance(walletId, hold.getAmount());

    hold.release();

    holdRepository.save(hold);

    LedgerEntry heldEntry = new LedgerEntry(
            walletId,
            paymentId,
            hold.getId(),
            LedgerEntryType.RELEASE,
            BalanceBucket.HELD,
            hold.getAmount().negate(),
            "Release payment funds",
            actorId
    );

    LedgerEntry availableEntry = new LedgerEntry(
            walletId,
            paymentId,
            hold.getId(),
            LedgerEntryType.RELEASE,
            BalanceBucket.AVAILABLE,
            hold.getAmount(),
            "Release payment funds",
            actorId
    );

    ledgerRepository.save(heldEntry);
    ledgerRepository.save(availableEntry);

    auditService.recordAction(
            actorId,
            "RELEASE_FUNDS",
            "WALLET",
            walletId,
            "Release payment funds",
            "{\"status\":\"ACTIVE\"}",
            "{\"paymentId\":" + paymentId
                    + ",\"amount\":"
                    + hold.getAmount().toPlainString()
                    + ",\"status\":\"RELEASED\"}"
    );

    return hold;
}
private WalletHold findPaymentHold(
        Long walletId,
        Long paymentId) {

    if (paymentId == null) {
        throw new IllegalArgumentException(
                "Payment ID is required");
    }

    WalletHold hold = holdRepository
            .findByPaymentId(paymentId)
            .orElseThrow(() -> new IllegalArgumentException(
                    "Payment hold not found"));

    if (!hold.getWalletId().equals(walletId)) {
        throw new IllegalStateException(
                "Hold does not belong to this wallet");
    }

    return hold;
}
private void validateHeldBalance(
        Long walletId,
        BigDecimal amount) {

    BigDecimal heldBalance =
            ledgerRepository.calculateBalance(
                    walletId,
                    BalanceBucket.HELD);

    if (heldBalance.compareTo(amount) < 0) {
        throw new IllegalStateException(
                "Insufficient held balance");
    }
}
@Transactional
public LedgerEntry topUp(
        Long walletId,
        BigDecimal amount,
        Long actorId,
        String reason,
        String fundingReference) {

    amount = validateAmount(amount);

    validateReason(reason);

    if (fundingReference == null
            || fundingReference.isBlank()
            || fundingReference.length() > 100) {

        throw new IllegalArgumentException(
                "Invalid funding reference");
    }

    Wallet wallet = getLockedWallet(walletId);

    var existingEntry =
            ledgerRepository.findByFundingReference(
                    fundingReference);

    if (existingEntry.isPresent()) {

        LedgerEntry entry = existingEntry.get();

        if (!Objects.equals(entry.getWalletId(), walletId)
                || entry.getAmount().compareTo(amount) != 0
                || !Objects.equals(entry.getCreatedBy(), actorId)
                || !Objects.equals(entry.getReason(), reason)
                || entry.getEntryType() != LedgerEntryType.TOP_UP
                || entry.getBucket() != BalanceBucket.AVAILABLE) {

            throw new IllegalStateException(
                    "Funding reference already used");
        }

        return entry;
    }

    validateWalletStatus(wallet);

    LedgerEntry entry = new LedgerEntry(
            walletId,
            null,
            null,
            LedgerEntryType.TOP_UP,
            BalanceBucket.AVAILABLE,
            amount,
            reason,
            actorId,
            fundingReference
    );

    entry = ledgerRepository.save(entry);

    recordTopUpAudit(
            walletId, amount, actorId, reason);

    return entry;
}

}
