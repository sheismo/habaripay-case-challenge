package com.habaripay.psp;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

class PayoutApiTest extends IntegrationTest {

    @Test
    void payoutIsTheLumpSumOfSettledTransactionsAfterFees() throws Exception {
        newVirtualAccountTransaction("10000", "NGN");
        settle(newCardTransaction("5000", "NGN"));

        JsonNode payout = postJson("/api/v1/payouts", Map.of("currency", "NGN"), 201);

        assertThat(payout.get("reference").asText()).startsWith("PYT-");
        assertThat(decimal(payout, "gross_amount")).isEqualByComparingTo("15000.00");
        assertThat(decimal(payout, "fee_amount")).isEqualByComparingTo("650.00");
        assertThat(decimal(payout, "net_amount")).isEqualByComparingTo("14350.00");
        assertThat(payout.get("transaction_count").asInt()).isEqualTo(2);
    }

    @Test
    void aN100TransactionAt5PercentPaysOutN95() throws Exception {
        newVirtualAccountTransaction("100", "NGN");

        JsonNode payout = postJson("/api/v1/payouts", Map.of("currency", "NGN"), 201);

        assertThat(decimal(payout, "net_amount")).isEqualByComparingTo("95.00");
    }

    @Test
    void pendingTransactionsAreLeftOutOfThePayout() throws Exception {
        newVirtualAccountTransaction("10000", "NGN");
        newCardTransaction("2000", "NGN");

        JsonNode payout = postJson("/api/v1/payouts", Map.of("currency", "NGN"), 201);

        assertThat(decimal(payout, "net_amount")).isEqualByComparingTo("9500.00");
        assertThat(payout.get("transaction_count").asInt()).isEqualTo(1);
    }

    @Test
    void moneyIsNeverPaidOutTwice() throws Exception {
        newVirtualAccountTransaction("10000", "NGN");
        postJson("/api/v1/payouts", Map.of("currency", "NGN"), 201);

        JsonNode problem = postJson("/api/v1/payouts", Map.of("currency", "NGN"), 409);

        assertThat(problem.get("detail").asText()).contains("No settled transactions");
    }

    @Test
    void aTransactionSettledAfterAPayoutGoesIntoTheNextOne() throws Exception {
        JsonNode card = newCardTransaction("5000", "NGN");
        newVirtualAccountTransaction("10000", "NGN");
        postJson("/api/v1/payouts", Map.of("currency", "NGN"), 201);

        settle(card);
        JsonNode second = postJson("/api/v1/payouts", Map.of("currency", "NGN"), 201);

        assertThat(decimal(second, "net_amount")).isEqualByComparingTo("4850.00");
        assertThat(second.get("transaction_count").asInt()).isEqualTo(1);
    }

    @Test
    void payoutsAreKeptSeparatePerCurrency() throws Exception {
        newVirtualAccountTransaction("10000", "NGN");
        newVirtualAccountTransaction("200", "USD");

        JsonNode ngn = postJson("/api/v1/payouts", Map.of("currency", "NGN"), 201);

        assertThat(decimal(ngn, "net_amount")).isEqualByComparingTo("9500.00");
        assertThat(decimal(balanceFor("USD"), "available")).isEqualByComparingTo("190.00");
    }

    @Test
    void currencyIsRequired() throws Exception {
        JsonNode problem = postJson("/api/v1/payouts", Map.of(), 400);

        assertThat(problem.get("errors").has("currency")).isTrue();
    }

    @Test
    void payoutsCanBeListed() throws Exception {
        newVirtualAccountTransaction("10000", "NGN");
        String reference = postJson("/api/v1/payouts", Map.of("currency", "NGN"), 201).get("reference").asText();

        JsonNode page = getJson("/api/v1/payouts", 200);

        assertThat(page.get("content")).hasSize(1);
        assertThat(page.get("content").get(0).get("reference").asText()).isEqualTo(reference);
    }

    @Test
    void overlappingPayoutRequestsPayOnlyOnce() throws Exception {
        newVirtualAccountTransaction("10000", "NGN");

        int callers = 4;
        ExecutorService pool = Executors.newFixedThreadPool(callers);
        CountDownLatch start = new CountDownLatch(1);
        List<Future<Integer>> results = new ArrayList<>();
        for (int i = 0; i < callers; i++) {
            Callable<Integer> call = () -> {
                start.await();
                return mvc.perform(post("/api/v1/payouts")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"currency\":\"NGN\"}"))
                        .andReturn().getResponse().getStatus();
            };
            results.add(pool.submit(call));
        }
        start.countDown();

        List<Integer> statuses = new ArrayList<>();
        for (Future<Integer> result : results) {
            statuses.add(result.get(30, TimeUnit.SECONDS));
        }
        pool.shutdown();

        assertThat(statuses.stream().filter(code -> code == 201).count()).isEqualTo(1);
        assertThat(statuses.stream().filter(code -> code == 409).count()).isEqualTo(callers - 1);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM payouts", Integer.class)).isEqualTo(1);
    }
}
