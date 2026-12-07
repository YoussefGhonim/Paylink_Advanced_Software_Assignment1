package com.paylink.accounts.api;

import com.paylink.accounts.domain.UserAccount;
import com.paylink.accounts.domain.Role;
import com.paylink.accounts.domain.VerificationLevel;
import com.paylink.accounts.domain.AccountStatus;

public record CustomerResponse(

        Long id,
        String fullName,
        String phone,
        Role role,
        VerificationLevel verificationLevel,
        AccountStatus status

) {

    public static CustomerResponse from(UserAccount user) {

        return new CustomerResponse(
                user.getId(),
                user.getFullName(),
                user.getPhone(),
                user.getRole(),
                user.getVerificationLevel(),
                user.getStatus()
        );
    }
}
