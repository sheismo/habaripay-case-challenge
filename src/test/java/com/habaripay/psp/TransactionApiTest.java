package com.habaripay.psp;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class TransactionApiTest extends IntegrationTest {

    @Test
    void cardTransactionStartsPendingWithA3PercentFee() throws Exception {
        JsonNode transaction = newCardTransaction("5000", "NGN");

        assertThat(transaction.get("channel").asText()).isEqualTo("CARD");
        assertThat(transaction.get("status").asText()).isEqualTo("PENDING");
        assertThat(decimal(transaction, "amount")).isEqualByComparingTo("5000.00");
        assertThat(decimal(transaction, "fee")).isEqualByComparingTo("150.00");
        assertThat(decimal(transaction, "net_amount")).isEqualByComparingTo("4850.00");
        assertThat(transaction.get("reference").asText()).startsWith("TXN-");
        assertThat(transaction.has("settled_at")).isFalse();
    }

    @Test
    void virtualAccountTransactionIsSettledStraightAwayWithA5PercentFee() throws Exception {
        JsonNode transaction = newVirtualAccountTransaction("10000", "USD");

        assertThat(transaction.get("channel").asText()).isEqualTo("VIRTUAL_ACCOUNT");
        assertThat(transaction.get("status").asText()).isEqualTo("SUCCESS");
        assertThat(decimal(transaction, "fee")).isEqualByComparingTo("500.00");
        assertThat(decimal(transaction, "net_amount")).isEqualByComparingTo("9500.00");
        assertThat(transaction.has("settled_at")).isTrue();
        assertThat(transaction.get("account_name").asText()).isEqualTo("John Babawale");
        assertThat(transaction.has("card_last4")).isFalse();
    }

    @Test
    void everyTransactionGetsItsOwnReference() throws Exception {
        String first = newCardTransaction("1000", "NGN").get("reference").asText();
        String second = newCardTransaction("1000", "NGN").get("reference").asText();

        assertThat(first).isNotEqualTo(second);
    }

    @Test
    void neitherTheFullCardNumberNorTheCvvIsReturnedOrStored() throws Exception {
        JsonNode transaction = newCardTransaction("5000", "NGN");

        assertThat(transaction.get("card_last4").asText()).isEqualTo("4444");
        assertThat(transaction.has("card_number")).isFalse();
        assertThat(transaction.has("cvv")).isFalse();

        String storedRow = jdbc.queryForObject("SELECT t::text FROM transactions t", String.class);
        assertThat(storedRow).contains("4444").doesNotContain("55555555");
    }

    @ParameterizedTest
    @CsvSource({
            "card_number, 4111 1111 1111 1112",
            "card_number, 1234",
            "cvv, 12",
            "cvv, abc",
            "expiry_date, 13/30",
            "expiry_date, 2030-12",
            "currency, naira",
            "amount, 0",
            "amount, -5",
            "amount, 10.505",
            "cardholder_name, ''"
    })
    void rejectsInvalidCardDetails(String field, String value) throws Exception {
        Map<String, Object> payload = cardPayload("5000", "NGN");
        payload.put(field, value);

        JsonNode problem = postJson("/api/v1/transactions/card", payload, 400);

        assertThat(problem.get("errors").has(field)).isTrue();
    }

    @Test
    void rejectsAnExpiredCard() throws Exception {
        Map<String, Object> payload = cardPayload("5000", "NGN");
        payload.put("expiry_date", "01/20");

        JsonNode problem = postJson("/api/v1/transactions/card", payload, 422);

        assertThat(problem.get("detail").asText()).contains("expired");
    }

    @ParameterizedTest
    @CsvSource({
            "account_number, 12345",
            "account_number, abcdefghij",
            "bank_code, 05",
            "account_name, ''",
            "amount, 0"
    })
    void rejectsInvalidVirtualAccountDetails(String field, String value) throws Exception {
        Map<String, Object> payload = virtualAccountPayload("5000", "NGN");
        payload.put(field, value);

        JsonNode problem = postJson("/api/v1/transactions/virtual-account", payload, 400);

        assertThat(problem.get("errors").has(field)).isTrue();
    }

    @Test
    void listsTransactionsNewestFirstWithPaging() throws Exception {
        newVirtualAccountTransaction("1000", "NGN");
        newCardTransaction("2000", "NGN");
        String newest = newCardTransaction("3000", "NGN").get("reference").asText();

        JsonNode page = getJson("/api/v1/transactions?size=2", 200);

        assertThat(page.get("content")).hasSize(2);
        assertThat(page.get("content").get(0).get("reference").asText()).isEqualTo(newest);
        assertThat(page.get("total_elements").asLong()).isEqualTo(3);
        assertThat(page.get("total_pages").asInt()).isEqualTo(2);
    }

    @Test
    void listCanBeFilteredByStatusAndChannel() throws Exception {
        newVirtualAccountTransaction("1000", "NGN");
        newCardTransaction("2000", "NGN");

        JsonNode settled = getJson("/api/v1/transactions?status=SUCCESS", 200);
        JsonNode cards = getJson("/api/v1/transactions?channel=CARD", 200);

        assertThat(settled.get("content")).hasSize(1);
        assertThat(settled.get("content").get(0).get("channel").asText()).isEqualTo("VIRTUAL_ACCOUNT");
        assertThat(cards.get("content")).hasSize(1);
        assertThat(cards.get("content").get(0).get("status").asText()).isEqualTo("PENDING");
    }

    @Test
    void aTransactionCanBeFetchedByReference() throws Exception {
        String reference = newCardTransaction("5000", "NGN").get("reference").asText();

        JsonNode transaction = getJson("/api/v1/transactions/" + reference, 200);

        assertThat(transaction.get("reference").asText()).isEqualTo(reference);
        getJson("/api/v1/transactions/TXN-does-not-exist", 404);
    }
}
