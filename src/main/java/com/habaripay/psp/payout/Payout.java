package com.habaripay.psp.payout;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "payouts")
public class Payout {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false, updatable = false, unique = true)
    private String reference;

    @Column(nullable = false, updatable = false)
    private String currency;

    @Column(name = "gross_amount", nullable = false, updatable = false, precision = 19, scale = 2)
    private BigDecimal grossAmount;

    @Column(name = "fee_amount", nullable = false, updatable = false, precision = 19, scale = 2)
    private BigDecimal feeAmount;

    @Column(name = "net_amount", nullable = false, updatable = false, precision = 19, scale = 2)
    private BigDecimal netAmount;

    @Column(name = "transaction_count", nullable = false, updatable = false)
    private int transactionCount;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected Payout() {
    }

    public static Payout create(String currency, BigDecimal grossAmount, BigDecimal feeAmount,
                                int transactionCount, Instant now) {
        Payout payout = new Payout();
        payout.reference = "PYT-" + UUID.randomUUID();
        payout.currency = currency;
        payout.grossAmount = grossAmount;
        payout.feeAmount = feeAmount;
        payout.netAmount = grossAmount.subtract(feeAmount);
        payout.transactionCount = transactionCount;
        payout.createdAt = now;
        return payout;
    }

    public UUID getId() {
        return id;
    }

    public String getReference() {
        return reference;
    }

    public String getCurrency() {
        return currency;
    }

    public BigDecimal getGrossAmount() {
        return grossAmount;
    }

    public BigDecimal getFeeAmount() {
        return feeAmount;
    }

    public BigDecimal getNetAmount() {
        return netAmount;
    }

    public int getTransactionCount() {
        return transactionCount;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
