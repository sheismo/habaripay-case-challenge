package com.habaripay.psp.transaction;

import java.util.regex.Pattern;

/**
 * Helpers for working with card numbers without ever keeping more than the last four digits.
 */
public final class CardNumbers {

    private static final Pattern DIGITS = Pattern.compile("^[0-9]{13,19}$");

    private CardNumbers() {
    }

    public static String digitsOnly(String raw) {
        return raw.replaceAll("[ -]", "");
    }

    public static boolean isValid(String raw) {
        String digits = digitsOnly(raw);
        return DIGITS.matcher(digits).matches() && passesLuhn(digits);
    }

    public static String last4(String raw) {
        String digits = digitsOnly(raw);

        if (digits.length() < 4) {
            throw new IllegalArgumentException("Card number must contain at least four digits");
        }
        return digits.substring(digits.length() - 4);
    }

    private static boolean passesLuhn(String digits) {
        int sum = 0;
        boolean doubleIt = false;
        for (int i = digits.length() - 1; i >= 0; i--) {
            int digit = digits.charAt(i) - '0';
            if (doubleIt) {
                digit *= 2;
                if (digit > 9) {
                    digit -= 9;
                }
            }
            sum += digit;
            doubleIt = !doubleIt;
        }
        return sum % 10 == 0;
    }
}
