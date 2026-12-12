package com.paylink.payments.application;

import com.paylink.fees.application.FeeService;
import com.paylink.payments.application.port.BillerCatalog;
import com.paylink.payments.application.port.BillerGateway;
import com.paylink.payments.application.port.BillerResult;
import com.paylink.payments.application.port.CustomerDirectory;
import com.paylink.payments.application.port.PaymentNotifier;
import com.paylink.payments.application.port.WalletOperations;
import com.paylink.payments.infrastructure.PaymentRepository;
import com.paylink.settings.application.SettingsService;

import java.time.Clock;

public class PaymentService {

    public PaymentService(
            PaymentRepository paymentRepository,
            BillerCatalog billerCatalog,
            CustomerDirectory customerDirectory,
            WalletOperations walletOperations,
            BillerGateway billerGateway,
            PaymentNotifier notifier,
            FeeService feeService,
            SettingsService settingsService,
            Clock clock) {
        // not implemented yet (TDD red step)
    }

    public PaymentResult pay(PayCommand command) {
        throw new UnsupportedOperationException("Not implemented yet");
    }

    public PaymentResult handleBillerResult(String reference, BillerResult result) {
        throw new UnsupportedOperationException("Not implemented yet");
    }
}
