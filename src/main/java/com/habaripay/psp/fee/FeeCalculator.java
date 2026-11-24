package com.habaripay.psp.fee;

import java.math.BigDecimal;
import java.math.RoundingMode;

import com.habaripay.psp.transaction.PaymentChannel;
import org.springframework.stereotype.Component;

@Component
public class FeeCalculator {

    private final FeeProperties properties;

    public FeeCalculator(FeeProperties properties) {
        this.properties = properties;
    }

    public BigDecimal feeFor(PaymentChannel channel, BigDecimal amount) {
        BigDecimal rate = switch (channel) {
            case CARD -> properties.card();
            case VIRTUAL_ACCOUNT -> properties.virtualAccount();
        };
        return amount.multiply(rate).setScale(2, RoundingMode.HALF_UP);
    }
}
