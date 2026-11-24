package com.habaripay.psp.transaction;

import java.math.BigDecimal;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record CardTransactionRequest(
        @NotNull @DecimalMin(value = "0.01", message = "must be at least 0.01")
        @Digits(integer = 15, fraction = 2, message = "must have at most 2 decimal places") BigDecimal amount,
        @NotBlank @Size(max = 255) String description,
        @NotBlank @CardNumber String cardNumber,
        @NotBlank @Size(max = 100) String cardholderName,
        @NotBlank @Pattern(regexp = "^(0[1-9]|1[0-2])/\\d{2}$", message = "must be in MM/yy format") String expiryDate,
        @NotBlank @Pattern(regexp = "^\\d{3,4}$", message = "must be 3 or 4 digits") String cvv,
        @NotBlank @Pattern(regexp = "^[A-Z]{3}$", message = "must be a 3-letter currency code such as NGN") String currency) {

    /** Card data must never reach a log line, so the generated toString is replaced. */
    @Override
    public String toString() {
        return "CardTransactionRequest[amount=" + amount + ", currency=" + currency + ", card=masked]";
    }
}
