package org.roly.personalaccountant.domain.model.dto;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.roly.personalaccountant.domain.model.dto.Payment.PaymentType.FIXED;

import java.math.BigDecimal;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

class PaymentTest {

    private static final LocalDate DATE = LocalDate.of(2026, 1, 1);

    @Test
    void shouldRoundAmountToTwoDecimalPlaces() {
        Payment payment = new Payment(null, "Lunch", "Food", FIXED, new BigDecimal("10.005"), DATE);

        assertThat(payment.amount()).isEqualByComparingTo("10.01");
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = "   ")
    void shouldRejectInvalidDescription(String description) {
        assertThatThrownBy(() -> new Payment(null, description, "Food", FIXED, BigDecimal.valueOf(10), DATE))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void shouldRejectDescriptionLongerThan255Characters() {
        String description = "a".repeat(256);

        assertThatThrownBy(() -> new Payment(null, description, "Food", FIXED, BigDecimal.valueOf(10), DATE))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void shouldRejectCategoryLongerThan255Characters() {
        String category = "a".repeat(256);

        assertThatThrownBy(() -> new Payment(null, "Lunch", category, FIXED, BigDecimal.valueOf(10), DATE))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = "   ")
    void shouldRejectInvalidCategory(String category) {
        assertThatThrownBy(() -> new Payment(null, "Lunch", category, FIXED, BigDecimal.valueOf(10), DATE))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
