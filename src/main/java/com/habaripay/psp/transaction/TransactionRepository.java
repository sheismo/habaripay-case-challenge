package com.habaripay.psp.transaction;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface TransactionRepository
        extends JpaRepository<PaymentTransaction, UUID>, JpaSpecificationExecutor<PaymentTransaction> {

    Optional<PaymentTransaction> findByReference(String reference);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select t from PaymentTransaction t where t.reference = :reference")
    Optional<PaymentTransaction> findByReferenceForUpdate(@Param("reference") String reference);

    /**
     * Locks every settled, not-yet-paid-out transaction in a currency. A second payout running at the
     * same time waits here, then finds nothing left to pay.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            select t from PaymentTransaction t
            where t.status = com.habaripay.psp.transaction.TransactionStatus.SUCCESS
              and t.payoutId is null
              and t.currency = :currency
            order by t.createdAt, t.id
            """)
    List<PaymentTransaction> findPayableForUpdate(@Param("currency") String currency);

    @Query("""
            select new com.habaripay.psp.transaction.BalanceTotal(t.currency, t.status, sum(t.amount - t.feeAmount))
            from PaymentTransaction t
            where t.status = com.habaripay.psp.transaction.TransactionStatus.PENDING
               or (t.status = com.habaripay.psp.transaction.TransactionStatus.SUCCESS and t.payoutId is null)
            group by t.currency, t.status
            """)
    List<BalanceTotal> summarise();
}
