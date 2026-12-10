package org.roly.personalaccountant.domain.model.dto;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.LocalDate;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class DailyStatisticsTest {

    private static final LocalDate TEST_DATE = LocalDate.of(2026, 1, 1);

    private DailyStatistics dailyStatistics;

    @BeforeEach
    void setUp() {
        dailyStatistics = new DailyStatistics(TEST_DATE);
    }

    @Test
    void shouldReturnZeroWhenDayNotDone() {
        assertThat(dailyStatistics.getDailyDifference()).isZero();
    }

    @Test
    void shouldReturnReturnAllocationWhenDayDone() {
        dailyStatistics.setDayDone(true);

        assertThat(dailyStatistics.getDailyDifference()).isEqualByComparingTo(BigDecimal.TEN);
    }

    @Test
    void shouldCheckIfItsWeekEnd() {
        assertThat(dailyStatistics.isWeekEnd()).isFalse();
        dailyStatistics = new DailyStatistics(TEST_DATE.plusDays(2));
        assertThat(dailyStatistics.isWeekEnd()).isTrue();
    }

    @Test
    void shouldCheckIfItsWeekEndOnSaturday() {
        dailyStatistics = new DailyStatistics(TEST_DATE.plusDays(2));
        assertThat(dailyStatistics.isWeekEnd()).isTrue();
    }

    @Test
    void shouldReturnAllocationMinusExpenditureWhenDayDone() {
        dailyStatistics.setDayDone(true);
        dailyStatistics.addDailyExpenditure(BigDecimal.valueOf(4));

        assertThat(dailyStatistics.getDailyDifference()).isEqualByComparingTo(BigDecimal.valueOf(6));
    }

    @Test
    void shouldReturnDefaultAllocationOnWeekday() {
        assertThat(dailyStatistics.getDailyMaxAllocation()).isEqualByComparingTo(BigDecimal.TEN);
    }

    @Test
    void shouldReturnHigherAllocationOnSaturday() {
        dailyStatistics = new DailyStatistics(TEST_DATE.plusDays(2));

        assertThat(dailyStatistics.getDailyMaxAllocation()).isEqualByComparingTo(BigDecimal.valueOf(100));
    }

    @Test
    void shouldAccumulateDailyExpenditure() {
        dailyStatistics.addDailyExpenditure(BigDecimal.valueOf(3));
        dailyStatistics.addDailyExpenditure(BigDecimal.valueOf(2));

        assertThat(dailyStatistics.getDailyTotalExpenditure()).isEqualByComparingTo(BigDecimal.valueOf(5));
    }

    @Test
    void shouldBeSaturdayOnlyOnSaturday() {
        assertThat(dailyStatistics.isSaturday()).isFalse();
        assertThat(new DailyStatistics(TEST_DATE.plusDays(2)).isSaturday()).isTrue();
        assertThat(new DailyStatistics(TEST_DATE.plusDays(3)).isSaturday()).isFalse();
    }

    @Test
    void shouldCheckIfItsWeekEndOnSunday() {
        dailyStatistics = new DailyStatistics(TEST_DATE.plusDays(3));

        assertThat(dailyStatistics.isWeekEnd()).isTrue();
    }

    @Test
    void shouldReturnAllocationForGivenDate() {
        assertThat(DailyStatistics.allocationFor(TEST_DATE)).isEqualByComparingTo(BigDecimal.TEN);
        assertThat(DailyStatistics.allocationFor(TEST_DATE.plusDays(2))).isEqualByComparingTo(BigDecimal.valueOf(100));
    }

    @Test
    void shouldSumTotalAllocationAcrossRange() {
        assertThat(DailyStatistics.totalAllocation(TEST_DATE, TEST_DATE)).isEqualByComparingTo(BigDecimal.TEN);
        assertThat(DailyStatistics.totalAllocation(TEST_DATE, TEST_DATE.plusDays(6))).isEqualByComparingTo(BigDecimal.valueOf(160));
    }
}
