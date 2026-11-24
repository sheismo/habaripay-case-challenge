package com.habaripay.psp.transaction;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "transactions")
public class PaymentTransaction {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false, updatable = false, unique = true)
    private String reference;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, updatable = false)
    private PaymentChannel channel;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TransactionStatus status;

    @Column(nullable = false, updatable = false, precision = 19, scale = 2)
    private BigDecimal amount;

    @Column(name = "fee_amount", nullable = false, updatable = false, precision = 19, scale = 2)
    private BigDecimal feeAmount;

    @Column(nullable = false, updatable = false)
    private String currency;

    @Column(nullable = false, updatable = false)
    private String description;

    @Column(name = "card_last4", updatable = false)
    private String cardLast4;

    @Column(name = "cardholder_name", updatable = false)
    private String cardholderName;

    @Column(name = "account_name", updatable = false)
    private String accountName;

    @Column(name = "account_number", updatable = false)
    private String accountNumber;

    @Column(name = "bank_code", updatable = false)
    private String bankCode;

    @Column(name = "payout_id")
    private UUID payoutId;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "settled_at")
    private Instant settledAt;

    protected PaymentTransaction() {
    }

    private PaymentTransaction(String reference, PaymentChannel channel, TransactionStatus status,
                               BigDecimal amount, BigDecimal feeAmount, String currency,
                               String description, Instant now) {
        this.reference = reference;
        this.channel = channel;
        this.status = status;
        this.amount = amount;
        this.feeAmount = feeAmount;
        this.currency = currency;
        this.description = description;
        this.createdAt = now;
        if (status == TransactionStatus.SUCCESS) {
            this.settledAt = now;
        }
    }

    /** A card payment is recorded as pending until the card processor settles it. */
    public static PaymentTransaction card(String reference, BigDecimal amount, BigDecimal feeAmount,
                                          String currency, String description,
                                          String cardLast4, String cardholderName, Instant now) {
        PaymentTransaction transaction = new PaymentTransaction(
                reference, PaymentChannel.CARD, TransactionStatus.PENDING, amount, feeAmount, currency, description, now);
        transaction.cardLast4 = cardLast4;
        transaction.cardholderName = cardholderName;
        return transaction;
    }

    /** Money sent to a virtual account has already arrived, so it is settled on creation. */
    public static PaymentTransaction virtualAccount(String reference, BigDecimal amount, BigDecimal feeAmount,
                                                    String currency, String description, String accountName,
                                                    String accountNumber, String bankCode, Instant now) {
        PaymentTransaction transaction = new PaymentTransaction(
                reference, PaymentChannel.VIRTUAL_ACCOUNT, TransactionStatus.SUCCESS, amount, feeAmount,
                currency, description, now);
        transaction.accountName = accountName;
        transaction.accountNumber = accountNumber;
        transaction.bankCode = bankCode;
        return transaction;
    }

    public void markSettled(Instant at) {
        if (status == TransactionStatus.SUCCESS) {
            return;
        }
        this.status = TransactionStatus.SUCCESS;
        this.settledAt = at;
    }

    public void assignToPayout(UUID payout) {
        if (status != TransactionStatus.SUCCESS || payoutId != null) {
            throw new IllegalStateException("Transaction " + reference + " is not available for payout");
        }
        this.payoutId = payout;
    }

    public BigDecimal netAmount() {
        return amount.subtract(feeAmount);
    }

    public String getReference() {
        return reference;
    }

    public PaymentChannel getChannel() {
        return channel;
    }

    public TransactionStatus getStatus() {
        return status;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public BigDecimal getFeeAmount() {
        return feeAmount;
    }

    public String getCurrency() {
        return currency;
    }

    public String getDescription() {
        return description;
    }

    public String getCardLast4() {
        return cardLast4;
    }

    public String getCardholderName() {
        return cardholderName;
    }

    public String getAccountName() {
        return accountName;
    }

    public String getAccountNumber() {
        return accountNumber;
    }

    public String getBankCode() {
        return bankCode;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getSettledAt() {
        return settledAt;
    }
}
