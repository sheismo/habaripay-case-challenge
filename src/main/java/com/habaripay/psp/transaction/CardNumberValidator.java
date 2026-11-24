package com.habaripay.psp.transaction;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

public class CardNumberValidator implements ConstraintValidator<CardNumber, String> {

    @Override
    public boolean isValid(String value, ConstraintValidatorContext context) {
        // Presence is @NotBlank's job; this only judges what was actually supplied.
        return value == null || value.isBlank() || CardNumbers.isValid(value);
    }
}
