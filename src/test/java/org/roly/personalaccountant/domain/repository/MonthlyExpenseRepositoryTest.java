package org.roly.personalaccountant.domain.repository;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.util.stream.Stream;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.roly.personalaccountant.domain.model.entity.MonthlyExpenseEntity;
import org.roly.personalaccountant.domain.model.entity.SavingEntity;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest
class MonthlyExpenseRepositoryTest {

    private static final LocalDate START_DATE = LocalDate.of(2025, 5, 27);
    private static final LocalDate END_DATE = LocalDate.of(2025, 6, 26);

    @Autowired
    private MonthlyExpenseRepository repository;

    private MonthlyExpenseEntity month;
    private SavingEntity saving;

    @BeforeEach
    void setUp() {
        month = new MonthlyExpenseEntity(2025, 6, START_DATE, END_DATE, "June 2025");
        saving = new SavingEntity("Emergency", 10);
        month.addSaving(saving);
        month = repository.saveAndFlush(month);
    }

    @AfterEach
    void cleanUp() {
        repository.deleteAll();
        repository.flush();
    }

    @ParameterizedTest
    @MethodSource("datesInMonth")
    void shouldFindMonthOnlyForDatesInsideInclusiveRange(LocalDate date, boolean expectedMatch) {
        assertThat(repository.findByDateInRange(date).isPresent()).isEqualTo(expectedMatch);
    }

    @ParameterizedTest
    @MethodSource("overlapCases")
    void shouldDetectExpectedMonthOverlap(LocalDate startDate, LocalDate endDate, Long id, boolean expectedOverlap) {
        assertThat(repository.existsOverlappingMonth(startDate, endDate, id)).isEqualTo(expectedOverlap);
    }

    @Test
    void shouldExcludeCurrentMonthWhenCheckingOverlap() {
        assertThat(repository.existsOverlappingMonth(START_DATE, END_DATE, month.getId())).isFalse();
    }

    @Test
    void shouldFindMonthContainingSaving() {
        assertThat(repository.findExpenseBySavingId(saving.getId()).map(MonthlyExpenseEntity::getId))
                .contains(month.getId());
    }

    @Test
    void shouldReturnEmptyForUnknownSavingId() {
        assertThat(repository.findExpenseBySavingId(999_999L)).isEmpty();
    }

    private static Stream<Arguments> datesInMonth() {
        return Stream.of(
                Arguments.of(START_DATE, true),
                Arguments.of(START_DATE.plusDays(1), true),
                Arguments.of(END_DATE, true),
                Arguments.of(START_DATE.minusDays(1), false),
                Arguments.of(END_DATE.plusDays(1), false));
    }

    private static Stream<Arguments> overlapCases() {
        return Stream.of(
                Arguments.of(START_DATE, END_DATE, null, true),
                Arguments.of(START_DATE.minusDays(1), END_DATE, null, true),
                Arguments.of(START_DATE, END_DATE.plusDays(1), null, true),
                Arguments.of(START_DATE.plusDays(1), END_DATE.minusDays(1), null, true),
                Arguments.of(START_DATE.minusDays(10), START_DATE, null, true),
                Arguments.of(END_DATE, END_DATE.plusDays(10), null, true),
                Arguments.of(START_DATE, END_DATE, 999_999L, true),
                Arguments.of(START_DATE.minusDays(10), START_DATE.minusDays(1), null, false),
                Arguments.of(END_DATE.plusDays(1), END_DATE.plusDays(10), null, false));
    }

}
