package com.habaripay.psp.balance;

import java.math.BigDecimal;
import java.util.List;

public record BalanceResponse(List<CurrencyBalance> balances) {

    // available is settled money not yet paid out while pendingSettlement are card transactions stillpending
    public record CurrencyBalance(String currency, BigDecimal available, BigDecimal pendingSettlement) {
    }
}
