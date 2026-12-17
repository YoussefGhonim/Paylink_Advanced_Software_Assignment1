package com.paylink.accounts.infrastructure;

import com.paylink.accounts.domain.UserAccount;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface UserAccountRepository
        extends JpaRepository<UserAccount, Long> {

    Optional<UserAccount> findByPhone(String phone);

    Optional<UserAccount> findByNationalId(String nationalId);

    boolean existsByPhone(String phone);

    boolean existsByNationalId(String nationalId);
}
