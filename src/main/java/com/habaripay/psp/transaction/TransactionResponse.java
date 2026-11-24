package com.habaripay.psp.transaction;

import java.math.BigDecimal;
import java.time.Instant;

/** Null fields are omitted from the JSON, so card and virtual account payments show only their own details. */
public record TransactionResponse(
        String reference,
        PaymentChannel channel,
        TransactionStatus status,
        BigDecimal amount,
        BigDecimal fee,
        BigDecimal netAmount,
        String currency,
        String description,
        String cardLast4,
        String cardholderName,
        String accountName,
        String accountNumber,
        String bankCode,
        Instant createdAt,
        Instant settledAt) {

    public static TransactionResponse from(PaymentTransaction t) {
        return new TransactionResponse(
                t.getReference(), t.getChannel(), t.getStatus(), t.getAmount(), t.getFeeAmount(), t.netAmount(),
                t.getCurrency(), t.getDescription(), t.getCardLast4(), t.getCardholderName(), t.getAccountName(),
                t.getAccountNumber(), t.getBankCode(), t.getCreatedAt(), t.getSettledAt());
    }
}
