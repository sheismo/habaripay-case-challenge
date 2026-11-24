package com.habaripay.psp.fee;

import java.math.BigDecimal;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * Fee rates as fractions of the transaction amount, e.g. 0.03 for 3%.
 */
@Validated
@ConfigurationProperties(prefix = "psp.fees")
public record FeeProperties(
        @NotNull @DecimalMin("0.0") @DecimalMax("1.0") BigDecimal card,
        @NotNull @DecimalMin("0.0") @DecimalMax("1.0") BigDecimal virtualAccount) {
}
