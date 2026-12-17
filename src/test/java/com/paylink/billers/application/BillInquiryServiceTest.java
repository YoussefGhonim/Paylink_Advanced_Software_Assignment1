package com.paylink.billers.application;

import com.paylink.billers.domain.Biller;
import com.paylink.billers.domain.BillerCategory;
import com.paylink.billers.domain.BillerProtocol;
import com.paylink.billers.domain.BillerService;
import com.paylink.billers.infrastructure.BillerRepository;
import com.paylink.billers.infrastructure.BillerServiceRepository;
import com.paylink.billers.integration.BillLookup;
import com.paylink.billers.integration.BillerAdapter;
import com.paylink.billers.integration.BillerAdapterFactory;
import com.paylink.fees.application.FeeService;
import com.paylink.fees.domain.FeeRule;
import com.paylink.fees.infrastructure.FeePromotionRepository;
import com.paylink.fees.infrastructure.FeeRuleRepository;
import com.paylink.payments.application.port.BillerPaymentRequest;
import com.paylink.payments.application.port.BillerResult;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class BillInquiryServiceTest {

    private static final Long ELECTRICITY = 1L;
    private static final Long RECHARGE = 3L;
    private static final Map<String, String> METER = Map.of("meter_number", "12345678901");
    private static final Map<String, String> PHONE = Map.of("phone_number", "01012345678");

    private BillLookup electroCoAnswer;
    private BillerServiceRepository serviceRepository;
    private BillInquiryService inquiryService;

    @BeforeEach
    void setUp() {

        Biller electroCo = new Biller("ELECTROCO", "ElectroCo", BillerCategory.ELECTRICITY, BillerProtocol.REST_JSON);
        BillerService electricity = electroCo.addService(
                "Home electricity bill", new BigDecimal("5.00"), new BigDecimal("10000.00"));
        electricity.addInputField("meter_number", "Meter number", true, "[0-9]{11}");

        Biller topUpNet = new Biller("TOPUPNET", "TopUpNet", BillerCategory.MOBILE, BillerProtocol.ASYNC_CALLBACK);
        BillerService recharge = topUpNet.addService(
                "Mobile recharge", new BigDecimal("5.00"), new BigDecimal("1000.00"));
        recharge.addInputField("phone_number", "Mobile number", true, "01[0-9]{9}");

        serviceRepository = mock(BillerServiceRepository.class);
        when(serviceRepository.findById(ELECTRICITY)).thenReturn(Optional.of(electricity));
        when(serviceRepository.findById(RECHARGE)).thenReturn(Optional.of(recharge));
        CatalogService catalogService = new CatalogService(mock(BillerRepository.class), serviceRepository);

        FeeRuleRepository feeRules = mock(FeeRuleRepository.class);
        when(feeRules.findByServiceIdAndActiveTrue(ELECTRICITY))
                .thenReturn(Optional.of(FeeRule.fixed(ELECTRICITY, new BigDecimal("2.50"))));
        when(feeRules.findByServiceIdAndActiveTrue(RECHARGE))
                .thenReturn(Optional.of(FeeRule.percentage(RECHARGE, new BigDecimal("1.50"), new BigDecimal("1.00"))));
        FeeService feeService = new FeeService(feeRules, mock(FeePromotionRepository.class));

        BillerAdapterFactory adapters = new BillerAdapterFactory(List.of(electroCoAdapter(), topUpNetAdapter()));
        Clock clock = Clock.fixed(Instant.parse("2026-12-15T10:00:00Z"), ZoneId.of("Africa/Cairo"));

        inquiryService = new BillInquiryService(catalogService, adapters, feeService, clock);
    }

    @Test
    void shouldShowAmountFeeAndTotal() {

        electroCoAnswer = BillLookup.found(new BigDecimal("350.00"));

        BillQuote quote = inquiryService.inquire(ELECTRICITY, METER, null);

        assertEquals(new BigDecimal("350.00"), quote.billAmount());
        assertEquals(new BigDecimal("2.50"), quote.fee());
        assertEquals(new BigDecimal("352.50"), quote.total());
        assertTrue(quote.amountFromBiller());
    }

    @Test
    void shouldRefuseWrongInputBeforeAskingTheBiller() {

        InvalidBillerInputException error = assertThrows(InvalidBillerInputException.class, () ->
                inquiryService.inquire(ELECTRICITY, Map.of("meter_number", "12AB"), null));

        assertEquals(List.of("Meter number has the wrong format"), error.getProblems());
    }

    @Test
    void shouldRefuseUnknownService() {

        assertThrows(ServiceNotAvailableException.class, () -> inquiryService.inquire(99L, METER, null));
    }

    @Test
    void shouldReportUnknownMeter() {

        electroCoAnswer = BillLookup.notFound("ElectroCo does not know this meter");

        assertThrows(BillNotFoundException.class, () -> inquiryService.inquire(ELECTRICITY, METER, null));
    }

    @Test
    void shouldReportPaidBillAsNothingDue() {

        electroCoAnswer = BillLookup.found(new BigDecimal("0.00"));

        assertThrows(BillNotFoundException.class, () -> inquiryService.inquire(ELECTRICITY, METER, null));
    }

    @Test
    void shouldAskToTryLaterWhenBillerDoesNotAnswer() {

        electroCoAnswer = BillLookup.unavailable();

        assertThrows(BillerUnavailableException.class, () -> inquiryService.inquire(ELECTRICITY, METER, null));
    }

    @Test
    void shouldQuoteRechargeWithAmountChosenByCustomer() {

        BillQuote quote = inquiryService.inquire(RECHARGE, PHONE, new BigDecimal("50.00"));

        assertEquals(new BigDecimal("50.00"), quote.billAmount());
        assertEquals(new BigDecimal("1.00"), quote.fee());
        assertEquals(new BigDecimal("51.00"), quote.total());
        assertFalse(quote.amountFromBiller());
    }

    @Test
    void shouldRequireAmountForRecharge() {

        assertThrows(InvalidBillerInputException.class, () -> inquiryService.inquire(RECHARGE, PHONE, null));
    }

    @Test
    void shouldRefuseAmountOutsideServiceLimits() {

        assertThrows(InvalidBillerInputException.class, () ->
                inquiryService.inquire(RECHARGE, PHONE, new BigDecimal("5000.00")));
    }

    @Test
    void shouldSayBillerIsUnavailableWhenItHasNoIntegrationYet() {

        Biller netCo = new Biller("NETCO", "NetCo", BillerCategory.INTERNET, BillerProtocol.BATCH_CSV);
        BillerService internet = netCo.addService(
                "Home internet", new BigDecimal("50.00"), new BigDecimal("2000.00"));
        when(serviceRepository.findById(4L)).thenReturn(Optional.of(internet));

        assertThrows(BillerUnavailableException.class, () ->
                inquiryService.inquire(4L, Map.of(), new BigDecimal("100.00")));
    }

    private BillerAdapter electroCoAdapter() {

        return new BillerAdapter() {

            @Override
            public String billerCode() {
                return "ELECTROCO";
            }

            @Override
            public BillerResult pay(BillerPaymentRequest request) {
                throw new AssertionError("An inquiry must never pay");
            }

            @Override
            public BillLookup inquire(Map<String, String> input) {
                return electroCoAnswer;
            }
        };
    }

    private static BillerAdapter topUpNetAdapter() {

        return new BillerAdapter() {

            @Override
            public String billerCode() {
                return "TOPUPNET";
            }

            @Override
            public BillerResult pay(BillerPaymentRequest request) {
                throw new AssertionError("An inquiry must never pay");
            }
        };
    }
}
