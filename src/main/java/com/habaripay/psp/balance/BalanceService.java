package com.habaripay.psp.balance;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.TreeMap;
import java.util.stream.Collectors;

import com.habaripay.psp.balance.BalanceResponse.CurrencyBalance;
import com.habaripay.psp.transaction.BalanceTotal;
import com.habaripay.psp.transaction.TransactionRepository;
import com.habaripay.psp.transaction.TransactionStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class BalanceService {

    private static final BigDecimal ZERO = BigDecimal.ZERO.setScale(2, RoundingMode.UNNECESSARY);

    private final TransactionRepository transactionRepository;

    public BalanceService(TransactionRepository transactions) {
        this.transactionRepository = transactions;
    }

    @Transactional(readOnly = true)
    public BalanceResponse current() {
        var totalsByCurrency = transactionRepository.summarise().stream()
                .collect(Collectors.groupingBy(BalanceTotal::currency, TreeMap::new, Collectors.toList()));

        List<CurrencyBalance> balances = totalsByCurrency.entrySet().stream()
                .map(entry -> new CurrencyBalance(
                        entry.getKey(),
                        totalFor(entry.getValue(), TransactionStatus.SUCCESS),
                        totalFor(entry.getValue(), TransactionStatus.PENDING)))
                .toList();
        return new BalanceResponse(balances);
    }

    private static BigDecimal totalFor(List<BalanceTotal> totals, TransactionStatus status) {
        return totals.stream()
                .filter(total -> total.status() == status)
                .map(BalanceTotal::total)
                .findFirst()
                .orElse(ZERO);
    }
}
