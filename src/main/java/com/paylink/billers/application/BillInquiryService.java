package com.paylink.billers.application;

import com.paylink.billers.integration.BillerAdapterFactory;
import com.paylink.fees.application.FeeService;

import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.Clock;
import java.util.Map;

/**
 * Bill inquiry (FR-8): checks the customer's input, asks the biller how
 * much is due and adds PayLink's fee, so the customer sees amount, fee and
 * total before paying. Nothing is paid and no money is held here.
 */
@Service
public class BillInquiryService {

    private final CatalogService catalogService;
    private final BillerAdapterFactory adapters;
    private final FeeService feeService;
    private final Clock clock;

    public BillInquiryService(
            CatalogService catalogService, BillerAdapterFactory adapters, FeeService feeService, Clock clock) {
        this.catalogService = catalogService;
        this.adapters = adapters;
        this.feeService = feeService;
        this.clock = clock;
    }

    /**
     * @param amount only for services without bills (mobile recharge): the
     *               amount the customer wants to pay; ignored otherwise
     */
    public BillQuote inquire(Long serviceId, Map<String, String> input, BigDecimal amount) {
        throw new UnsupportedOperationException("Not implemented yet");
    }
}
