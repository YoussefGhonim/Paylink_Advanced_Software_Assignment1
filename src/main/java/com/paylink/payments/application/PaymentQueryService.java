package com.paylink.payments.application;

import com.paylink.fees.application.FeeService;
import com.paylink.payments.application.port.BillerCatalog;
import com.paylink.payments.domain.Payment;
import com.paylink.payments.infrastructure.PaymentRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;

/**
 * Read-only questions about payments: quote, status, history, support search.
 */
@Service
public class PaymentQueryService {

    private final PaymentRepository paymentRepository;
    private final BillerCatalog billerCatalog;
    private final FeeService feeService;
    private final Clock clock;

    public PaymentQueryService(
            PaymentRepository paymentRepository,
            BillerCatalog billerCatalog,
            FeeService feeService,
            Clock clock) {

        this.paymentRepository = paymentRepository;
        this.billerCatalog = billerCatalog;
        this.feeService = feeService;
        this.clock = clock;
    }

    /** The fee and total before paying (FR-8). Nothing is saved. */
    @Transactional(readOnly = true)
    public QuoteResult quote(Long serviceId, BigDecimal billAmount) {

        if (serviceId == null || billAmount == null || billAmount.signum() <= 0) {
            throw new IllegalArgumentException("Service and a positive bill amount are required");
        }

        String billerCode = billerCatalog.findBillerCode(serviceId)
                .orElseThrow(() -> new UnknownServiceException(serviceId));

        BigDecimal fee = feeService.quoteFee(serviceId, billerCode, billAmount, LocalDate.now(clock));

        return new QuoteResult(serviceId, billerCode, billAmount, fee, billAmount.add(fee));
    }

    /**
     * A customer's own payment. Someone else's payment looks "not found",
     * so its existence is not revealed.
     */
    @Transactional(readOnly = true)
    public PaymentView findForCustomer(String reference, Long customerId) {

        Payment payment = paymentRepository.findByReference(reference)
                .filter(found -> found.getCustomerId().equals(customerId))
                .orElseThrow(() -> new PaymentNotFoundException(reference));

        return PaymentView.from(payment);
    }

    /** The customer's payments, newest first (FR-20). */
    @Transactional(readOnly = true)
    public List<PaymentView> historyForCustomer(Long customerId) {

        return paymentRepository.findByCustomerIdOrderByCreatedAtDescIdDesc(customerId)
                .stream()
                .map(PaymentView::from)
                .toList();
    }

    /** Support search by reference, with the full state history (FR-20). */
    @Transactional(readOnly = true)
    public PaymentDetails findForSupport(String reference) {

        Payment payment = paymentRepository.findByReference(reference)
                .orElseThrow(() -> new PaymentNotFoundException(reference));

        return PaymentDetails.from(payment);
    }
}
