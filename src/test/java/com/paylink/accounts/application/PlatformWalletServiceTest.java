package com.paylink.accounts.application;

import com.paylink.accounts.domain.Wallet;
import com.paylink.accounts.infrastructure.WalletRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class PlatformWalletServiceTest {

    private WalletRepository walletRepository;
    private PlatformWalletService platformWalletService;

    @BeforeEach
    void setUp() {

        walletRepository = mock(WalletRepository.class);

        platformWalletService =
                new PlatformWalletService(walletRepository);
    }

    @Test
    void shouldReturnPlatformWalletId() {

        Wallet wallet = mock(Wallet.class);

        when(wallet.getId()).thenReturn(15L);

        when(walletRepository.findPlatformWallet())
                .thenReturn(Optional.of(wallet));

        Long result =
                platformWalletService.getPlatformWalletId();

        assertEquals(15L, result);

        verify(walletRepository).findPlatformWallet();
    }

    @Test
    void shouldRejectMissingPlatformWallet() {

        when(walletRepository.findPlatformWallet())
                .thenReturn(Optional.empty());

        assertThrows(
                IllegalStateException.class,
                () -> platformWalletService
                        .getPlatformWalletId()
        );
    }
}
