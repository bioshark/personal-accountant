package org.roly.personalaccountant.utils;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;

class PaymentsGeneratorTest {

    @Test
    void shouldInitializeEmptyMonthWithInclusiveDates() {
        LocalDate startDate = LocalDate.of(2025, 5, 27);
        LocalDate endDate = LocalDate.of(2025, 5, 29);

        var payments = PaymentsGenerator.initializeEmptyMonth(startDate, endDate);

        assertThat(payments.keySet()).containsExactly(startDate, startDate.plusDays(1), endDate);
        assertThat(payments).hasSize(3);
        assertThat(payments.values()).allMatch(List::isEmpty);
    }
}
