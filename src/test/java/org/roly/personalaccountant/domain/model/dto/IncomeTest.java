package org.roly.personalaccountant.domain.model.dto;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

class IncomeTest {

    private static final LocalDate DATE = LocalDate.of(2026, 1, 1);

    @Test
    void shouldRejectSourceLongerThan255Characters() {
        String source = "a".repeat(256);

        assertThatThrownBy(() -> new Income(null, source, DATE, BigDecimal.valueOf(10)))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = "   ")
    void shouldRejectInvalidSource(String source) {
        assertThatThrownBy(() -> new Income(null, source, DATE, BigDecimal.valueOf(10)))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
