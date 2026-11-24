package com.habaripay.psp;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;

/**
 * Runs the whole application against a real PostgreSQL started by Testcontainers (Docker is required).
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(PostgresContainerConfig.class)
public abstract class IntegrationTest {

    protected static final String CARD_NUMBER = "5555 5555 5555 4444";

    @Autowired
    protected MockMvc mvc;

    @Autowired
    protected ObjectMapper json;

    @Autowired
    protected JdbcTemplate jdbc;

    @BeforeEach
    void cleanDatabase() {
        jdbc.execute("TRUNCATE TABLE transactions, payouts");
    }

    protected JsonNode postJson(String url, Map<String, ?> body, int expectedStatus) throws Exception {
        String response = mvc.perform(post(url)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(body)))
                .andExpect(status().is(expectedStatus))
                .andReturn().getResponse().getContentAsString();
        return parse(response);
    }

    protected JsonNode getJson(String url, int expectedStatus) throws Exception {
        String response = mvc.perform(get(url))
                .andExpect(status().is(expectedStatus))
                .andReturn().getResponse().getContentAsString();
        return parse(response);
    }

    private JsonNode parse(String body) throws Exception {
        return json.readerFor(JsonNode.class)
                .with(DeserializationFeature.USE_BIG_DECIMAL_FOR_FLOATS)
                .readTree(body);
    }

    protected static Map<String, Object> cardPayload(String amount, String currency) {
        Map<String, Object> payload = new HashMap<>();
        payload.put("amount", amount);
        payload.put("description", "Airtime purchase");
        payload.put("card_number", CARD_NUMBER);
        payload.put("cardholder_name", "Victor Anuebunwa");
        payload.put("expiry_date", "12/50");
        payload.put("cvv", "373");
        payload.put("currency", currency);
        return payload;
    }

    protected static Map<String, Object> virtualAccountPayload(String amount, String currency) {
        Map<String, Object> payload = new HashMap<>();
        payload.put("amount", amount);
        payload.put("description", "Data purchase");
        payload.put("account_name", "John Babawale");
        payload.put("account_number", "5555555555");
        payload.put("bank_code", "058");
        payload.put("currency", currency);
        return payload;
    }

    protected JsonNode newCardTransaction(String amount, String currency) throws Exception {
        return postJson("/api/v1/transactions/card", cardPayload(amount, currency), 201);
    }

    protected JsonNode newVirtualAccountTransaction(String amount, String currency) throws Exception {
        return postJson("/api/v1/transactions/virtual-account", virtualAccountPayload(amount, currency), 201);
    }

    protected Map<String, Object> settlementPayload(JsonNode transaction) {
        Map<String, Object> payload = new HashMap<>();
        payload.put("amount", transaction.get("amount").asText());
        payload.put("reference", transaction.get("reference").asText());
        payload.put("card_number", CARD_NUMBER);
        payload.put("currency", transaction.get("currency").asText());
        return payload;
    }

    protected JsonNode settle(JsonNode transaction) throws Exception {
        return postJson("/api/v1/settlements", settlementPayload(transaction), 200);
    }

    protected JsonNode balanceFor(String currency) throws Exception {
        for (JsonNode balance : getJson("/api/v1/balance", 200).get("balances")) {
            if (balance.get("currency").asText().equals(currency)) {
                return balance;
            }
        }
        throw new AssertionError("No balance reported for " + currency);
    }

    protected static BigDecimal decimal(JsonNode node, String field) {
        return node.get(field).decimalValue();
    }
}
