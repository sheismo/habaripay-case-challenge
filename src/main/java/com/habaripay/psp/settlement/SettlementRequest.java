package com.habaripay.psp.settlement;

import java.math.BigDecimal;

import com.habaripay.psp.transaction.CardNumber;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

/** What the card processor tells us when it has paid out a card transaction. */
public record SettlementRequest(
        @NotNull @DecimalMin("0.01") BigDecimal amount,
        @NotBlank String reference,
        @NotBlank @CardNumber String cardNumber,
        @NotBlank @Pattern(regexp = "^[A-Z]{3}$", message = "must be a 3-letter currency code such as NGN") String currency) {

    @Override
    public String toString() {
        return "SettlementRequest[reference=" + reference + ", amount=" + amount + ", currency=" + currency + ", card=masked]";
    }
}
