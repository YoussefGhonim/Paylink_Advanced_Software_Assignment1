package com.paylink.accounts.api;

import com.paylink.accounts.application.FundingService;
import com.paylink.accounts.domain.LedgerEntry;
import com.paylink.accounts.domain.Role;
import com.paylink.accounts.domain.UserAccount;
import com.paylink.accounts.security.CurrentAccountService;

import jakarta.validation.Valid;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/wallet/top-up")
public class FundingController {

    private final FundingService fundingService;
    private final CurrentAccountService currentAccountService;
    private final boolean simulatedCardApproval;

    public FundingController(
            FundingService fundingService,
            CurrentAccountService currentAccountService,
            @Value("${paylink.simulation.card-approved:false}")
            boolean simulatedCardApproval) {

        this.fundingService = fundingService;
        this.currentAccountService = currentAccountService;
        this.simulatedCardApproval = simulatedCardApproval;
    }

    @PostMapping("/card")
    public LedgerEntryResponse cardTopUp(
            @Valid @RequestBody CardTopUpRequest request,
            Authentication authentication) {

        UserAccount customer =
                currentAccountService.getCurrentAccount(
                        authentication);

        if (customer.getRole() != Role.CUSTOMER) {

            throw new AccessDeniedException(
                    "Only customers can perform card top-ups");
        }

        LedgerEntry entry = fundingService.cardTopUp(
                customer.getId(),
                request.amount(),
                simulatedCardApproval,
                request.fundingReference()
        );

        return LedgerEntryResponse.from(entry);
    }

    @PostMapping("/cash")
    public LedgerEntryResponse cashTopUp(
            @Valid @RequestBody CashTopUpRequest request,
            Authentication authentication) {

        UserAccount agent =
                currentAccountService.getCurrentAccount(
                        authentication);

        if (agent.getRole() != Role.AGENT) {

            throw new AccessDeniedException(
                    "Only agents can perform cash top-ups");
        }

        LedgerEntry entry = fundingService.agentCashTopUp(
                request.customerId(),
                agent.getId(),
                request.amount(),
                request.fundingReference()
        );

        return LedgerEntryResponse.from(entry);
    }
}
