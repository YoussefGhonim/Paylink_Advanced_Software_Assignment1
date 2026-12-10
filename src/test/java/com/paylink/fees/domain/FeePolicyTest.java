package com.paylink.fees.domain;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class FeePolicyTest {

    private final FeePolicy policy = new FeePolicy();

    private final FeeStrategy electricityFee =
            new FixedFeeStrategy(new BigDecimal("2.50"));

    // ElectroCo has a zero-fee promotion for all of December 2026
    private final Promotion decemberPromotion =
            new Promotion(
                    "ELECTROCO",
                    LocalDate.of(2026, 12, 1),
                    LocalDate.of(2026, 12, 31),
                    new BigDecimal("0.00"));

    private final BigDecimal billAmount = new BigDecimal("350.00");

    @Test
    void shouldUseStrategyFeeWhenNoPromotionExists() {

        BigDecimal fee = policy.calculateFee(
                electricityFee, billAmount, "ELECTROCO",
                LocalDate.of(2026, 12, 15), List.of());

        assertEquals(new BigDecimal("2.50"), fee);
    }

    @Test
    void shouldChargeZeroFeeDuringPromotion() {

        BigDecimal fee = policy.calculateFee(
                electricityFee, billAmount, "ELECTROCO",
                LocalDate.of(2026, 12, 15), List.of(decemberPromotion));

        assertEquals(new BigDecimal("0.00"), fee);
    }

    @Test
    void shouldIncludePromotionStartAndEndDays() {

        assertEquals(new BigDecimal("0.00"), policy.calculateFee(
                electricityFee, billAmount, "ELECTROCO",
                LocalDate.of(2026, 12, 1), List.of(decemberPromotion)));

        assertEquals(new BigDecimal("0.00"), policy.calculateFee(
                electricityFee, billAmount, "ELECTROCO",
                LocalDate.of(2026, 12, 31), List.of(decemberPromotion)));
    }

    @Test
    void shouldChargeNormalFeeOutsidePromotionPeriod() {

        assertEquals(new BigDecimal("2.50"), policy.calculateFee(
                electricityFee, billAmount, "ELECTROCO",
                LocalDate.of(2026, 11, 30), List.of(decemberPromotion)));

        assertEquals(new BigDecimal("2.50"), policy.calculateFee(
                electricityFee, billAmount, "ELECTROCO",
                LocalDate.of(2027, 1, 1), List.of(decemberPromotion)));
    }

    @Test
    void shouldChargeNormalFeeForOtherBillers() {

        BigDecimal fee = policy.calculateFee(
                electricityFee, billAmount, "AQUACO",
                LocalDate.of(2026, 12, 15), List.of(decemberPromotion));

        assertEquals(new BigDecimal("2.50"), fee);
    }

    @Test
    void shouldRejectPromotionThatEndsBeforeItStarts() {

        assertThrows(IllegalArgumentException.class,
                () -> new Promotion(
                        "ELECTROCO",
                        LocalDate.of(2026, 12, 31),
                        LocalDate.of(2026, 12, 1),
                        new BigDecimal("0.00")));
    }
}
