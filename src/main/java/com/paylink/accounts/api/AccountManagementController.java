package com.paylink.accounts.api;

import com.paylink.accounts.application.AccountService;
import com.paylink.accounts.domain.Role;
import com.paylink.accounts.domain.UserAccount;
import com.paylink.accounts.security.CurrentAccountService;

import jakarta.validation.Valid;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;

import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/accounts")
public class AccountManagementController {

    private final AccountService accountService;
    private final CurrentAccountService currentAccountService;

    public AccountManagementController(
            AccountService accountService,
            CurrentAccountService currentAccountService) {

        this.accountService = accountService;
        this.currentAccountService = currentAccountService;
    }

    @PostMapping("/{id}/verify")
    public CustomerResponse verifyCustomer(
            @PathVariable("id") Long customerId,
            Authentication authentication) {

        UserAccount admin = getAuthorizedAccount(
                authentication, Role.ADMIN);

        UserAccount customer = accountService.verifyCustomer(
                customerId,
                admin.getId()
        );

        return CustomerResponse.from(customer);
    }

    @PostMapping("/{id}/block")
    public CustomerResponse blockCustomer(
            @PathVariable("id") Long customerId,
            @Valid @RequestBody AccountStatusRequest request,
            Authentication authentication) {

        UserAccount support = getAuthorizedAccount(
                authentication, Role.SUPPORT);

        UserAccount customer = accountService.blockCustomer(
                customerId,
                support.getId(),
                request.reason()
        );

        return CustomerResponse.from(customer);
    }

    @PostMapping("/{id}/unblock")
    public CustomerResponse unblockCustomer(
            @PathVariable("id") Long customerId,
            @Valid @RequestBody AccountStatusRequest request,
            Authentication authentication) {

        UserAccount support = getAuthorizedAccount(
                authentication, Role.SUPPORT);

        UserAccount customer = accountService.unblockCustomer(
                customerId,
                support.getId(),
                request.reason()
        );

        return CustomerResponse.from(customer);
    }

    private UserAccount getAuthorizedAccount(
            Authentication authentication,
            Role requiredRole) {

        UserAccount account =
                currentAccountService.getCurrentAccount(
                        authentication);

        if (account.getRole() != requiredRole) {

            throw new AccessDeniedException(
                    "You are not authorized to perform this action");
        }

        return account;
    }
}
