package com.paylink.billers.application;

import com.paylink.billers.domain.BillerService;
import com.paylink.billers.integration.BillLookup;
import com.paylink.billers.integration.BillerAdapterFactory;
import com.paylink.billers.integration.UnknownBillerException;
import com.paylink.fees.application.FeeService;

import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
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

        BillerService service = catalogService.availableService(serviceId);
        Map<String, String> values = input == null ? Map.of() : input;

        List<String> problems = service.validateInput(values);
        if (!problems.isEmpty()) {
            throw new InvalidBillerInputException(problems);
        }

        String billerCode = service.getBiller().getCode();
        BillLookup lookup;
        try {
            lookup = adapters.adapterFor(billerCode).inquire(values);
        } catch (UnknownBillerException e) {
            // an admin added the biller, but its integration is not built yet (hard case #8)
            throw new BillerUnavailableException(billerCode);
        }

        BigDecimal billAmount = switch (lookup.status()) {
            case FOUND -> requireSomethingDue(lookup.amountDue());
            case NO_BILL -> requireAmount(amount);
            case NOT_FOUND -> throw new BillNotFoundException(lookup.message());
            case UNAVAILABLE -> throw new BillerUnavailableException(billerCode);
        };

        if (!service.acceptsAmount(billAmount)) {
            throw new InvalidBillerInputException(List.of("Amount must be between "
                    + service.getMinAmount() + " and " + service.getMaxAmount()));
        }

        BigDecimal fee = feeService.quoteFee(serviceId, billerCode, billAmount, LocalDate.now(clock));

        boolean amountFromBiller = lookup.status() == BillLookup.Status.FOUND;

        return new BillQuote(serviceId, billerCode, billAmount, fee, billAmount.add(fee), amountFromBiller);
    }

    private static BigDecimal requireSomethingDue(BigDecimal amountDue) {

        if (amountDue == null || amountDue.signum() <= 0) {
            throw new BillNotFoundException("Nothing is due on this account");
        }

        return amountDue;
    }

    private static BigDecimal requireAmount(BigDecimal amount) {

        if (amount == null || amount.signum() <= 0) {
            throw new InvalidBillerInputException(List.of("Amount is required for this service"));
        }

        return amount;
    }
}
