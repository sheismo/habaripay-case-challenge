package com.habaripay.psp.settlement;

import java.time.Clock;

import com.habaripay.psp.common.ApiException;
import com.habaripay.psp.transaction.CardNumbers;
import com.habaripay.psp.transaction.PaymentChannel;
import com.habaripay.psp.transaction.PaymentTransaction;
import com.habaripay.psp.transaction.TransactionRepository;
import com.habaripay.psp.transaction.TransactionResponse;
import com.habaripay.psp.transaction.TransactionStatus;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SettlementService {

    private static final Logger log = LoggerFactory.getLogger(SettlementService.class);

    private final TransactionRepository transactions;
    private final Clock clock;

    public SettlementService(TransactionRepository transactions, Clock clock) {
        this.transactions = transactions;
        this.clock = clock;
    }

    /**
     * Processors retry callbacks, so settling a transaction that is already settled is not an error:
     * it returns the transaction as it stands.
     */
    @Transactional
    public TransactionResponse settle(SettlementRequest request) {
        PaymentTransaction transaction = transactions.findByReferenceForUpdate(request.reference())
                .orElseThrow(() -> ApiException.notFound("No transaction with reference " + request.reference()));

        if (transaction.getChannel() != PaymentChannel.CARD) {
            throw ApiException.unprocessable("Only card transactions are settled by a card processor");
        }
        if (transaction.getAmount().compareTo(request.amount()) != 0) {
            throw ApiException.unprocessable("Settlement amount does not match the transaction amount");
        }
        if (!transaction.getCurrency().equals(request.currency())) {
            throw ApiException.unprocessable("Settlement currency does not match the transaction currency");
        }
        if (!transaction.getCardLast4().equals(CardNumbers.last4(request.cardNumber()))) {
            throw ApiException.unprocessable("Settlement card does not match the card used for the transaction");
        }

        if (transaction.getStatus() == TransactionStatus.PENDING) {
            transaction.markSettled(clock.instant());
            log.info("Transaction {} settled", transaction.getReference());
        }
        return TransactionResponse.from(transaction);
    }
}
