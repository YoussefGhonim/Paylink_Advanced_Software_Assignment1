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
        throw new UnsupportedOperationException("Not implemented yet");
    }

    /** 35050 piasters becomes 350.50 pounds. */
    public static BigDecimal toPounds(long piasters) {
        throw new UnsupportedOperationException("Not implemented yet");
    }

    public static V2PaymentRequest toV2(ElectroCoPayCall call) {
        throw new UnsupportedOperationException("Not implemented yet");
    }

    public static ElectroCoPayAnswer fromV2(V2PaymentResult result) {
        throw new UnsupportedOperationException("Not implemented yet");
    }

    public static ElectroCoBillAnswer fromV2(V2Bill bill) {
        throw new UnsupportedOperationException("Not implemented yet");
    }
}
