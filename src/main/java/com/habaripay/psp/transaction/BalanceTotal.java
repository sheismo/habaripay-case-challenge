package com.habaripay.psp.transaction;

import java.math.BigDecimal;

/** Sum of what the merchant would receive (amount minus fee) for one currency and status. */
public record BalanceTotal(String currency, TransactionStatus status, BigDecimal total) {
}
