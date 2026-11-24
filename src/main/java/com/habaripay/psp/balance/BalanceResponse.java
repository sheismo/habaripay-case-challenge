package com.habaripay.psp.balance;

import java.math.BigDecimal;
import java.util.List;

public record BalanceResponse(List<CurrencyBalance> balances) {

    /**
     * Both figures are what the merchant would actually receive, that is the amount less the processing fee.
     * {@code available} is settled money not yet paid out; {@code pendingSettlement} is still waiting on the processor.
     */
    public record CurrencyBalance(String currency, BigDecimal available, BigDecimal pendingSettlement) {
    }
}
