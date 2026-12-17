package com.paylink.billers.integration.electroco.v2;

import com.paylink.billers.integration.electroco.ElectroCoBillAnswer;
import com.paylink.billers.integration.electroco.ElectroCoPayAnswer;
import com.paylink.billers.integration.electroco.ElectroCoPayCall;

import java.math.BigDecimal;

/**
 * ElectroCo v2 change request: new field names and amounts in piasters
 * (1 pound = 100 piasters). This class translates between v2 and what the
 * ElectroCo adapter already understands, so the adapter does not change.
 */
public final class ElectroCoV2Translator {

    private ElectroCoV2Translator() {
    }

    /** 350.00 pounds becomes 35000 piasters. A part of a piaster is refused, never rounded. */
    public static long toPiasters(BigDecimal pounds) {

        try {
            return pounds.movePointRight(2).longValueExact();
        } catch (ArithmeticException e) {
            throw new IllegalArgumentException("Amount " + pounds + " is not a whole number of piasters", e);
        }
    }

    /** 35050 piasters becomes 350.50 pounds. */
    public static BigDecimal toPounds(long piasters) {
        return BigDecimal.valueOf(piasters, 2);
    }

    public static V2PaymentRequest toV2(ElectroCoPayCall call) {
        return new V2PaymentRequest(call.meterNumber(), toPiasters(call.amount()), call.reference());
    }

    public static ElectroCoPayAnswer fromV2(V2PaymentResult result) {

        String status = switch (String.valueOf(result.result())) {
            case "ACCEPTED" -> "PAID";
            case "DECLINED" -> "REJECTED";
            default -> "UNKNOWN";
        };

        return new ElectroCoPayAnswer(result.clientReference(), status, result.receiptId(), result.declineCode());
    }

    public static ElectroCoBillAnswer fromV2(V2Bill bill) {
        return new ElectroCoBillAnswer(bill.meterId(), toPounds(bill.duePiasters()), bill.currency());
    }
}
