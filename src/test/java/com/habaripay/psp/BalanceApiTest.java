package com.habaripay.psp;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;

class BalanceApiTest extends IntegrationTest {

    @Test
    void emptyWhenThereAreNoTransactions() throws Exception {
        assertThat(getJson("/api/v1/balance", 200).get("balances")).isEmpty();
    }

    @Test
    void separatesAvailableFromPendingSettlement() throws Exception {
        newVirtualAccountTransaction("10000", "NGN");
        settle(newCardTransaction("5000", "NGN"));
        newCardTransaction("2000", "NGN");

        JsonNode balance = balanceFor("NGN");

        assertThat(decimal(balance, "available")).isEqualByComparingTo("14350.00");
        assertThat(decimal(balance, "pending_settlement")).isEqualByComparingTo("1940.00");
    }

    @Test
    void settlingMovesMoneyFromPendingToAvailable() throws Exception {
        JsonNode pending = newCardTransaction("5000", "NGN");
        assertThat(decimal(balanceFor("NGN"), "available")).isEqualByComparingTo("0.00");
        assertThat(decimal(balanceFor("NGN"), "pending_settlement")).isEqualByComparingTo("4850.00");

        settle(pending);

        assertThat(decimal(balanceFor("NGN"), "available")).isEqualByComparingTo("4850.00");
        assertThat(decimal(balanceFor("NGN"), "pending_settlement")).isEqualByComparingTo("0.00");
    }

    @Test
    void payoutsComeOffTheAvailableBalance() throws Exception {
        newVirtualAccountTransaction("10000", "NGN");
        newCardTransaction("2000", "NGN");

        postJson("/api/v1/payouts", Map.of("currency", "NGN"), 201);

        JsonNode balance = balanceFor("NGN");
        assertThat(decimal(balance, "available")).isEqualByComparingTo("0.00");
        assertThat(decimal(balance, "pending_settlement")).isEqualByComparingTo("1940.00");
    }

    @Test
    void reportsEachCurrencyOnItsOwn() throws Exception {
        newVirtualAccountTransaction("10000", "NGN");
        newVirtualAccountTransaction("200", "USD");

        assertThat(getJson("/api/v1/balance", 200).get("balances")).hasSize(2);
        assertThat(decimal(balanceFor("NGN"), "available")).isEqualByComparingTo("9500.00");
        assertThat(decimal(balanceFor("USD"), "available")).isEqualByComparingTo("190.00");
    }
}
