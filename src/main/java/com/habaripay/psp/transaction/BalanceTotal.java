package com.habaripay.psp.transaction;

import java.math.BigDecimal;

public record BalanceTotal(String currency, TransactionStatus status, BigDecimal total) {
}
