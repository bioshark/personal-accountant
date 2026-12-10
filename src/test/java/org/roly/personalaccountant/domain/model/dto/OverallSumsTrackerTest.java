package org.roly.personalaccountant.domain.model.dto;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.within;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.stream.IntStream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.roly.personalaccountant.domain.model.dto.Payment.PaymentType;

class OverallSumsTrackerTest {

    private static final Set<LocalDate> DATES = IntStream.range(0, 30)
            .mapToObj(i -> LocalDate.now().plusDays(i))
            .collect(LinkedHashSet::new, LinkedHashSet::add, LinkedHashSet::addAll);
    private static final String MORTGAGE = "mortgage";
    private static final Payment FIXED_PAYMENT_MORTGAGE = new Payment(1L, "House", MORTGAGE, PaymentType.FIXED,
            BigDecimal.valueOf(1000), LocalDate.now());
    private static final String FOOD = "food";
    private static final Payment DAILY_PAYMENT_FOOD = new Payment(1L, "Food", FOOD, PaymentType.DAILY,
            BigDecimal.valueOf(12.3), LocalDate.now());
    private static final String MEDIA = "media";
    private static final Payment LEISURE_PAYMENT_MUSIC = new Payment(1L, "Music", MEDIA, PaymentType.LEISURE,
            BigDecimal.valueOf(44.9), LocalDate.now());
    private static final String ETF = "etf";
    private static final Payment SAVING_PAYMENT_ETF = new Payment(1L, "Etf", ETF, PaymentType.SAVING,
            BigDecimal.valueOf(150), LocalDate.now());
    private static final Income WAGE_INCOME = new Income(null, "Wage", LocalDate.now(), BigDecimal.valueOf(3000));

    private OverallSumsTracker overallSumsTracker;

    @BeforeEach
    void setUp() {
        overallSumsTracker = new OverallSumsTracker(DATES);
    }

    @Test
    void shouldUpdateStatisticsOnFixedPayment() {
        overallSumsTracker.onAdd(FIXED_PAYMENT_MORTGAGE);

        assertThat(overallSumsTracker.getCashLeft()).isEqualByComparingTo("-1000.00");
        assertThat(overallSumsTracker.getFixedExpenseTotal()).isEqualByComparingTo("1000.00");
    }

    @Test
    void shouldUpdateStatisticsOnDailyPayment() {
        overallSumsTracker.onAdd(DAILY_PAYMENT_FOOD);

        assertThat(overallSumsTracker.getCashLeft()).isEqualByComparingTo("-12.30");
        assertThat(overallSumsTracker.getDailyExpenseTotal()).isEqualByComparingTo("12.30");
        assertThat(overallSumsTracker.getDailyPayments().get(LocalDate.now()).getDailyTotalExpenditure()).isEqualByComparingTo("12.30");
    }

    @Test
    void shouldUpdateStatisticsOnLeisurePayment() {
        overallSumsTracker.onAdd(LEISURE_PAYMENT_MUSIC);

        assertThat(overallSumsTracker.getCashLeft()).isEqualByComparingTo("-44.90");
        assertThat(overallSumsTracker.getLeisureExpenseTotal()).isEqualByComparingTo("44.90");
    }

    @Test
    void shouldUpdateStatisticsOnSavingPayment() {
        overallSumsTracker.onAdd(SAVING_PAYMENT_ETF);

        assertThat(overallSumsTracker.getCashLeft()).isEqualByComparingTo("-150.00");
        assertThat(overallSumsTracker.getSavingExpenseTotal()).isEqualByComparingTo("150.00");
    }

    @Test
    void shouldUpdateStatisticsOnIncome() {
        overallSumsTracker.onAdd(WAGE_INCOME);

        assertThat(overallSumsTracker.getCashTotal()).isEqualByComparingTo("3000.00");
        assertThat(overallSumsTracker.getCashLeft()).isEqualByComparingTo("3000.00");
    }

    @Test
    void shouldNetIncomeAndPaymentsCorrectly() {
        overallSumsTracker.onAdd(WAGE_INCOME);
        overallSumsTracker.onAdd(FIXED_PAYMENT_MORTGAGE);
        overallSumsTracker.onAdd(DAILY_PAYMENT_FOOD);

        assertThat(overallSumsTracker.getCashTotal()).isEqualByComparingTo("3000.00");
        assertThat(overallSumsTracker.getCashLeft()).isEqualByComparingTo("1987.70");
        assertThat(overallSumsTracker.getFixedExpenseTotal()).isEqualByComparingTo("1000.00");
        assertThat(overallSumsTracker.getDailyExpenseTotal()).isEqualByComparingTo("12.30");
    }

    @Test
    void shouldAdjustUnallocatedPercentageOnAddSaving() {
        Saving saving = new Saving(null, "Emergency Fund", 30);
        overallSumsTracker.addSaving(saving);

        Saving unallocated = overallSumsTracker.getSavings().getFirst();
        assertThat(unallocated.getName()).isEqualTo("Unallocated");
        assertThat(unallocated.getPercentage()).isEqualTo(70D);
    }

    @Test
    void shouldThrowWhenSavingExceedsUnallocated() {
        overallSumsTracker.addSaving(new Saving(null, "Fund A", 60));

        assertThatThrownBy(() -> overallSumsTracker.addSaving(new Saving(null, "Fund B", 50)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("higher than unallocated");
    }

    @Test
    void shouldRestoreUnallocatedOnRemoveSaving() {
        Saving saving = new Saving(null, "Emergency Fund", 30);
        overallSumsTracker.addSaving(saving);
        overallSumsTracker.removeSaving(saving);

        Saving unallocated = overallSumsTracker.getSavings().getFirst();
        assertThat(unallocated.getPercentage()).isEqualTo(100D);
    }

    @Test
    void shouldComputeTotalDailyAllocation() {
        BigDecimal totalAllocation = overallSumsTracker.getTotalDailyAllocation();

        assertThat(totalAllocation).isPositive();
        BigDecimal expected = DATES.stream()
                .map(d -> d.getDayOfWeek() == java.time.DayOfWeek.SATURDAY ? BigDecimal.valueOf(100) : BigDecimal.TEN)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        assertThat(totalAllocation).isEqualByComparingTo(expected);
    }

    @Test
    void shouldComputeTotalDailyDiffOnlyForDoneDays() {
        assertThat(overallSumsTracker.getTotalDailyDiff()).isZero();

        overallSumsTracker.onAdd(DAILY_PAYMENT_FOOD);
        overallSumsTracker.getDailyPayments().get(LocalDate.now()).setDayDone(true);

        BigDecimal expectedAllocation = LocalDate.now().getDayOfWeek() == java.time.DayOfWeek.SATURDAY
                ? BigDecimal.valueOf(100) : BigDecimal.TEN;
        assertThat(overallSumsTracker.getTotalDailyDiff())
                .isEqualByComparingTo(expectedAllocation.subtract(BigDecimal.valueOf(12.3)));
    }

    @Test
    void shouldComputeSplitTotalsMatchingPercentages() {
        overallSumsTracker.onAdd(WAGE_INCOME);
        overallSumsTracker.onAdd(FIXED_PAYMENT_MORTGAGE);
        overallSumsTracker.onAdd(DAILY_PAYMENT_FOOD);
        overallSumsTracker.onAdd(LEISURE_PAYMENT_MUSIC);
        overallSumsTracker.onAdd(SAVING_PAYMENT_ETF);
        BigDecimal cashLeft = BigDecimal.valueOf(3000 - 1000 - 12.3 - 44.9 - 150);

        assertThat(overallSumsTracker.getCoreTotal()).isEqualByComparingTo("1012.30");
        assertThat(overallSumsTracker.getWantTotal()).isEqualByComparingTo("44.90");
        assertThat(overallSumsTracker.getSaveTotal()).isEqualByComparingTo(BigDecimal.valueOf(150).add(cashLeft));
        assertThat(overallSumsTracker.getCoreTotal().add(overallSumsTracker.getWantTotal()).add(overallSumsTracker.getSaveTotal()))
                .isEqualByComparingTo("3000.00");
        assertThat(overallSumsTracker.getPercentages().getCorePercentage())
                .isCloseTo(overallSumsTracker.getCoreTotal().doubleValue() / 3000D * 100, within(0.001));
    }

    @Test
    void shouldKeepPercentagesAtZeroWhenThereIsNoIncome() {
        overallSumsTracker.onAdd(FIXED_PAYMENT_MORTGAGE);
        overallSumsTracker.onAdd(LEISURE_PAYMENT_MUSIC);

        Percentages percentages = overallSumsTracker.getPercentages();

        assertThat(percentages.getCorePercentage()).isZero();
        assertThat(percentages.getWantPercentage()).isZero();
        assertThat(percentages.getSavePercentage()).isZero();
    }

    @Test
    void shouldComputePercentagesWhenIncomeIsFullySpent() {
        overallSumsTracker.onAdd(new Income(null, "Wage", LocalDate.now(), BigDecimal.valueOf(1000)));
        overallSumsTracker.onAdd(FIXED_PAYMENT_MORTGAGE);

        Percentages percentages = overallSumsTracker.getPercentages();

        assertThat(percentages.getCorePercentage()).isCloseTo(100D, within(0.001));
        assertThat(percentages.getWantPercentage()).isZero();
        assertThat(percentages.getSavePercentage()).isZero();
    }

    @Test
    void shouldLeaveStatisticsUnchangedWhenDailyPaymentDayIsUnknown() {
        overallSumsTracker.onAdd(WAGE_INCOME);
        Payment unknownDay = new Payment(1L, "Food", FOOD, PaymentType.DAILY, BigDecimal.valueOf(12.3), LocalDate.now().minusDays(1));

        assertThatThrownBy(() -> overallSumsTracker.onAdd(unknownDay)).isInstanceOf(NullPointerException.class);
        assertThat(overallSumsTracker.getCashLeft()).isEqualByComparingTo("3000.00");
        assertThat(overallSumsTracker.getCashTotal()).isEqualByComparingTo("3000.00");
        assertThat(overallSumsTracker.getDailyExpenseTotal()).isZero();
    }

    @Test
    void shouldComputePercentagesCorrectly() {
        overallSumsTracker.onAdd(WAGE_INCOME);
        overallSumsTracker.onAdd(FIXED_PAYMENT_MORTGAGE);
        overallSumsTracker.onAdd(DAILY_PAYMENT_FOOD);
        overallSumsTracker.onAdd(LEISURE_PAYMENT_MUSIC);
        overallSumsTracker.onAdd(SAVING_PAYMENT_ETF);
        double expectedCore = (12.3D + 1000D) / 3000D * 100;
        double expectedWant = 44.9D / 3000D * 100;
        double cashLeft = 3000D - 1000D - 12.3D - 44.9D - 150D;
        double expectedSave = (150D + cashLeft) / 3000D * 100;

        Percentages percentages = overallSumsTracker.getPercentages();

        assertThat(percentages.getCorePercentage()).isCloseTo(expectedCore, within(0.001));
        assertThat(percentages.getWantPercentage()).isCloseTo(expectedWant, within(0.001));
        assertThat(percentages.getSavePercentage()).isCloseTo(expectedSave, within(0.001));
    }
}
