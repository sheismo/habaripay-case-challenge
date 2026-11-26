package com.habaripay.psp.fee;

import java.math.BigDecimal;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties(prefix = "psp.fees")
public record FeeProperties(
        // gotten from properties file (0.3 for card and 0.5 for vAcct)
        @NotNull @DecimalMin("0.0") @DecimalMax("1.0") BigDecimal card,
        @NotNull @DecimalMin("0.0") @DecimalMax("1.0") BigDecimal virtualAccount) {
}
