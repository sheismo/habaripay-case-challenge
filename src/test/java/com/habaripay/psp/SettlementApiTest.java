package com.habaripay.psp;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;

class SettlementApiTest extends IntegrationTest {

    @Test
    void settlingMovesAPendingCardTransactionToSuccess() throws Exception {
        JsonNode pending = newCardTransaction("5000", "NGN");

        JsonNode settled = settle(pending);

        assertThat(settled.get("reference").asText()).isEqualTo(pending.get("reference").asText());
        assertThat(settled.get("status").asText()).isEqualTo("SUCCESS");
        assertThat(settled.has("settled_at")).isTrue();
        assertThat(getJson("/api/v1/transactions/" + pending.get("reference").asText(), 200)
                .get("status").asText()).isEqualTo("SUCCESS");
    }

    @Test
    void settlingTheSameTransactionTwiceIsHarmless() throws Exception {
        JsonNode pending = newCardTransaction("5000", "NGN");

        JsonNode first = settle(pending);
        JsonNode second = settle(pending);

        assertThat(second.get("status").asText()).isEqualTo("SUCCESS");
        assertThat(second.get("settled_at").asText()).isEqualTo(first.get("settled_at").asText());
    }

    @Test
    void unknownReferenceIsNotFound() throws Exception {
        Map<String, Object> payload = settlementPayload(newCardTransaction("5000", "NGN"));
        payload.put("reference", "TXN-does-not-exist");

        postJson("/api/v1/settlements", payload, 404);
    }

    @Test
    void amountMustMatchTheTransaction() throws Exception {
        JsonNode pending = newCardTransaction("5000", "NGN");
        Map<String, Object> payload = settlementPayload(pending);
        payload.put("amount", "4999.00");

        postJson("/api/v1/settlements", payload, 422);

        assertThat(getJson("/api/v1/transactions/" + pending.get("reference").asText(), 200)
                .get("status").asText()).isEqualTo("PENDING");
    }

    @Test
    void currencyMustMatchTheTransaction() throws Exception {
        Map<String, Object> payload = settlementPayload(newCardTransaction("5000", "NGN"));
        payload.put("currency", "USD");

        postJson("/api/v1/settlements", payload, 422);
    }

    @Test
    void cardMustMatchTheOneUsedForTheTransaction() throws Exception {
        Map<String, Object> payload = settlementPayload(newCardTransaction("5000", "NGN"));
        payload.put("card_number", "4111 1111 1111 1111");

        postJson("/api/v1/settlements", payload, 422);
    }

    @Test
    void virtualAccountTransactionsCannotBeSettledByAProcessor() throws Exception {
        JsonNode virtualAccount = newVirtualAccountTransaction("5000", "NGN");

        postJson("/api/v1/settlements", settlementPayload(virtualAccount), 422);
    }

    @Test
    void rejectsAMalformedSettlement() throws Exception {
        Map<String, Object> payload = settlementPayload(newCardTransaction("5000", "NGN"));
        payload.put("card_number", "1234");

        JsonNode problem = postJson("/api/v1/settlements", payload, 400);

        assertThat(problem.get("errors").has("card_number")).isTrue();
    }
}
