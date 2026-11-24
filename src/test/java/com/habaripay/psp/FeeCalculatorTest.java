package com.habaripay.psp;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;

import com.habaripay.psp.fee.FeeCalculator;
import com.habaripay.psp.fee.FeeProperties;
import com.habaripay.psp.transaction.PaymentChannel;
import org.junit.jupiter.api.Test;

class FeeCalculatorTest {

    private final FeeCalculator calculator =
            new FeeCalculator(new FeeProperties(new BigDecimal("0.03"), new BigDecimal("0.05")));

    @Test
    void charges3PercentOnCardPayments() {
        assertThat(calculator.feeFor(PaymentChannel.CARD, new BigDecimal("5000.00"))).isEqualByComparingTo("150.00");
    }

    @Test
    void charges5PercentOnVirtualAccountPayments() {
        assertThat(calculator.feeFor(PaymentChannel.VIRTUAL_ACCOUNT, new BigDecimal("100.00")))
                .isEqualByComparingTo("5.00");
    }

    @Test
    void roundsHalfUpToTwoDecimalPlaces() {
        assertThat(calculator.feeFor(PaymentChannel.CARD, new BigDecimal("10.50"))).isEqualByComparingTo("0.32");
        assertThat(calculator.feeFor(PaymentChannel.VIRTUAL_ACCOUNT, new BigDecimal("0.10")))
                .isEqualByComparingTo("0.01");
    }
}
