package com.habaripay.psp.payout;

import java.math.BigDecimal;
import java.time.Clock;
import java.util.List;

import com.habaripay.psp.common.ApiException;
import com.habaripay.psp.common.PageResponse;
import com.habaripay.psp.common.Paging;
import com.habaripay.psp.transaction.PaymentTransaction;
import com.habaripay.psp.transaction.TransactionRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PayoutService {

    private static final Logger log = LoggerFactory.getLogger(PayoutService.class);

    private final TransactionRepository transactions;
    private final PayoutRepository payouts;
    private final Clock clock;

    public PayoutService(TransactionRepository transactions, PayoutRepository payouts, Clock clock) {
        this.transactions = transactions;
        this.payouts = payouts;
        this.clock = clock;
    }

    /**
     * Pays out every settled transaction in the currency that has not been paid out yet, as one lump sum
     * with the processing fees taken off. The transactions are locked first, so two overlapping requests
     * can never pay the same money twice.
     */
    @Transactional
    public PayoutResponse create(CreatePayoutRequest request) {
        List<PaymentTransaction> payable = transactions.findPayableForUpdate(request.currency());
        if (payable.isEmpty()) {
            throw ApiException.conflict("No settled transactions are available for payout in " + request.currency());
        }

        BigDecimal gross = payable.stream().map(PaymentTransaction::getAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal fees = payable.stream().map(PaymentTransaction::getFeeAmount).reduce(BigDecimal.ZERO, BigDecimal::add);

        Payout payout = payouts.save(Payout.create(request.currency(), gross, fees, payable.size(), clock.instant()));
        payable.forEach(transaction -> transaction.assignToPayout(payout.getId()));

        log.info("Payout {} created: {} transactions, net {} {}",
                payout.getReference(), payable.size(), payout.getNetAmount(), payout.getCurrency());
        return PayoutResponse.from(payout);
    }

    @Transactional(readOnly = true)
    public PageResponse<PayoutResponse> list(int page, int size) {
        return PageResponse.from(payouts.findAll(Paging.newestFirst(page, size)).map(PayoutResponse::from));
    }
}
