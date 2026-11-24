package com.habaripay.psp.transaction;

import java.math.BigDecimal;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record VirtualAccountTransactionRequest(
        @NotNull @DecimalMin(value = "0.01", message = "must be at least 0.01")
        @Digits(integer = 15, fraction = 2, message = "must have at most 2 decimal places") BigDecimal amount,
        @NotBlank @Size(max = 255) String description,
        @NotBlank @Size(max = 100) String accountName,
        @NotBlank @Pattern(regexp = "^\\d{10}$", message = "must be a 10-digit account number") String accountNumber,
        @NotBlank @Pattern(regexp = "^\\d{3,6}$", message = "must be a 3 to 6 digit bank code") String bankCode,
        @NotBlank @Pattern(regexp = "^[A-Z]{3}$", message = "must be a 3-letter currency code such as NGN") String currency) {
}
