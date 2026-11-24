package com.habaripay.psp;

import static org.assertj.core.api.Assertions.assertThat;

import com.habaripay.psp.transaction.CardNumbers;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class CardNumbersTest {

    @ParameterizedTest
    @ValueSource(strings = {"5555 5555 5555 4444", "4111-1111-1111-1111", "4111111111111111"})
    void acceptsNumbersThatPassTheLuhnCheck(String number) {
        assertThat(CardNumbers.isValid(number)).isTrue();
    }

    @ParameterizedTest
    @ValueSource(strings = {"4111 1111 1111 1112", "1234", "abcd efgh ijkl mnop", "5555 5555 5555 44444444 4444"})
    void rejectsEverythingElse(String number) {
        assertThat(CardNumbers.isValid(number)).isFalse();
    }

    @Test
    void keepsOnlyTheLastFourDigits() {
        assertThat(CardNumbers.last4("5555 5555 5555 4444")).isEqualTo("4444");
    }
}
