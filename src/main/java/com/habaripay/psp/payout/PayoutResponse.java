package com.habaripay.psp.payout;

import java.math.BigDecimal;
import java.time.Instant;

public record PayoutResponse(
        String reference,
        String currency,
        BigDecimal grossAmount,
        BigDecimal feeAmount,
        BigDecimal netAmount,
        int transactionCount,
        Instant createdAt) {

    public static PayoutResponse from(Payout payout) {
        return new PayoutResponse(
                payout.getReference(), payout.getCurrency(), payout.getGrossAmount(), payout.getFeeAmount(),
                payout.getNetAmount(), payout.getTransactionCount(), payout.getCreatedAt());
    }
}
