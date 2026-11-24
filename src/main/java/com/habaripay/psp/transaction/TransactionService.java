package com.habaripay.psp.transaction;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.UUID;

import com.habaripay.psp.common.ApiException;
import com.habaripay.psp.common.PageResponse;
import com.habaripay.psp.common.Paging;
import com.habaripay.psp.fee.FeeCalculator;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class TransactionService {

    private static final Logger log = LoggerFactory.getLogger(TransactionService.class);
    private static final DateTimeFormatter EXPIRY_FORMAT = DateTimeFormatter.ofPattern("MM/yy");

    private final TransactionRepository transactions;
    private final FeeCalculator fees;
    private final Clock clock;

    public TransactionService(TransactionRepository transactions, FeeCalculator fees, Clock clock) {
        this.transactions = transactions;
        this.fees = fees;
        this.clock = clock;
    }

    @Transactional
    public TransactionResponse createCardTransaction(CardTransactionRequest request) {
        YearMonth expiry = YearMonth.parse(request.expiryDate(), EXPIRY_FORMAT);
        if (expiry.isBefore(YearMonth.now(clock))) {
            throw ApiException.unprocessable("Card has expired");
        }

        BigDecimal amount = request.amount().setScale(2);
        PaymentTransaction transaction = PaymentTransaction.card(
                newReference(),
                amount,
                fees.feeFor(PaymentChannel.CARD, amount),
                request.currency(),
                request.description(),
                CardNumbers.last4(request.cardNumber()),
                request.cardholderName(),
                clock.instant());

        PaymentTransaction saved = transactions.save(transaction);
        log.info("Card transaction {} created, status {}", saved.getReference(), saved.getStatus());
        return TransactionResponse.from(saved);
    }

    @Transactional
    public TransactionResponse createVirtualAccountTransaction(VirtualAccountTransactionRequest request) {
        BigDecimal amount = request.amount().setScale(2);
        PaymentTransaction transaction = PaymentTransaction.virtualAccount(
                newReference(),
                amount,
                fees.feeFor(PaymentChannel.VIRTUAL_ACCOUNT, amount),
                request.currency(),
                request.description(),
                request.accountName(),
                request.accountNumber(),
                request.bankCode(),
                clock.instant());

        PaymentTransaction saved = transactions.save(transaction);
        log.info("Virtual account transaction {} created, status {}", saved.getReference(), saved.getStatus());
        return TransactionResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public TransactionResponse get(String reference) {
        return transactions.findByReference(reference)
                .map(TransactionResponse::from)
                .orElseThrow(() -> ApiException.notFound("No transaction with reference " + reference));
    }

    @Transactional(readOnly = true)
    public PageResponse<TransactionResponse> list(
            TransactionStatus status, PaymentChannel channel, int page, int size) {
        Specification<PaymentTransaction> filter = (root, query, cb) -> cb.conjunction();
        if (status != null) {
            filter = filter.and((root, query, cb) -> cb.equal(root.get("status"), status));
        }
        if (channel != null) {
            filter = filter.and((root, query, cb) -> cb.equal(root.get("channel"), channel));
        }
        return PageResponse.from(
                transactions.findAll(filter, Paging.newestFirst(page, size)).map(TransactionResponse::from));
    }

    private static String newReference() {
        return "TXN-" + UUID.randomUUID();
    }
}
