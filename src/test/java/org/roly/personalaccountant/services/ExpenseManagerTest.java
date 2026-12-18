package org.roly.personalaccountant.services;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.roly.personalaccountant.domain.model.dto.Payment.PaymentType.DAILY;
import static org.roly.personalaccountant.domain.model.dto.Payment.PaymentType.FIXED;
import static org.roly.personalaccountant.domain.model.dto.Payment.PaymentType.LEISURE;
import static org.roly.personalaccountant.domain.model.dto.Payment.PaymentType.SAVING;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.Month;
import java.time.YearMonth;
import java.util.List;
import java.util.function.Consumer;
import java.util.stream.Stream;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Named;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.roly.personalaccountant.domain.model.dto.DailyStatistics;
import org.roly.personalaccountant.domain.model.dto.Income;
import org.roly.personalaccountant.domain.model.dto.MonthDetail;
import org.roly.personalaccountant.domain.model.dto.MonthSummary;
import org.roly.personalaccountant.domain.model.dto.Payment;
import org.roly.personalaccountant.domain.model.dto.Saving;
import org.roly.personalaccountant.domain.model.entity.MonthlyExpenseEntity;
import org.roly.personalaccountant.domain.model.entity.PendingPaymentEntity;
import org.roly.personalaccountant.domain.model.entity.RecurringPaymentTemplate;
import org.roly.personalaccountant.domain.model.services.ExpenseManager;
import org.roly.personalaccountant.domain.model.services.MonthClosedException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest
class ExpenseManagerTest {

    private static final LocalDate START_DATE = LocalDate.of(2025, Month.MAY, 27);
    private static final LocalDate END_DATE = LocalDate.of(2025, Month.JUNE, 27);
    public static final Income INVALID_INCOME = new Income(null, "salariu", START_DATE.minusDays(1), BigDecimal.valueOf(1122.0));
    public static final Income WAGE_INCOME = new Income(null, "Wage", START_DATE.plusDays(1), BigDecimal.valueOf(1122.0));
    private static final LocalDate PAYMENT_DATE = LocalDate.of(2025, Month.JUNE, 10);
    private static final YearMonth EXPENSE_MONTH = YearMonth.of(2025, Month.JUNE);
    private static final String EXPENSE_MONTH_NAME = "June 2025";
    private static final String FOOD = "food";
    private static final String MEDIA = "media";
    private static final LocalDate NEXT_START_DATE = LocalDate.of(2025, Month.JUNE, 28);
    private static final YearMonth NEXT_MONTH = YearMonth.of(2025, Month.JULY);
    private static final RecurringPaymentTemplate RENT = new RecurringPaymentTemplate("Rent", BigDecimal.valueOf(900), "House", FIXED);
    private static final RecurringPaymentTemplate ETF = new RecurringPaymentTemplate("ETF", BigDecimal.valueOf(200), "Etf", SAVING);
    private static final RecurringPaymentTemplate LUNCH = new RecurringPaymentTemplate("Lunch", BigDecimal.valueOf(10), FOOD, DAILY);
    
    @Autowired
    private ExpenseManager manager;

    @BeforeEach
    void setUp() {
        manager.addNewMonthlyExpense(null, START_DATE, null, List.of());
    }

    @AfterEach
    void cleanUp() {
        manager.clearExpenses();
    }

    @Test
    void shouldCreateExpense() {
        assertThat(manager.getMonthSummaries()).singleElement().satisfies(summary -> {
            assertThat(summary.yearMonth()).isEqualTo(EXPENSE_MONTH);
            assertThat(summary.startDate()).isEqualTo(START_DATE);
            assertThat(summary.expenseName()).isEqualTo(EXPENSE_MONTH_NAME);
        });
        assertThat(manager.getExpense(EXPENSE_MONTH).getPayments()).hasSize(32);
    }

    @Test
    void shouldSummariseIncomeFixedAndCashLeftPerMonthInStartDateOrder() {
        manager.addNewMonthlyExpense(null, NEXT_START_DATE, null, List.of());
        manager.addIncome(WAGE_INCOME);
        manager.addPayment(new Payment(null, "Rent", "House", FIXED, BigDecimal.valueOf(500), PAYMENT_DATE));
        manager.addPayment(new Payment(null, "Lunch", FOOD, DAILY, BigDecimal.valueOf(20.5), PAYMENT_DATE));

        List<MonthSummary> summaries = manager.getMonthSummaries();

        assertThat(summaries).extracting(MonthSummary::yearMonth).containsExactly(EXPENSE_MONTH, NEXT_MONTH);
        assertThat(summaries.getFirst().cashTotal()).isEqualByComparingTo(WAGE_INCOME.value());
        assertThat(summaries.getFirst().fixedExpenseTotal()).isEqualByComparingTo(BigDecimal.valueOf(500));
        assertThat(summaries.getFirst().cashLeft()).isEqualByComparingTo(manager.getExpense(EXPENSE_MONTH).getStatistics().getCashLeft());
        assertThat(summaries.getFirst().cashLeft()).isEqualByComparingTo("601.50");
        assertThat(summaries.getLast().cashTotal()).isZero();
        assertThat(summaries.getLast().fixedExpenseTotal()).isZero();
        assertThat(summaries.getLast().cashLeft()).isZero();
        assertThat(summaries.getLast().endDate()).isEqualTo(manager.getExpense(NEXT_MONTH).getEndDate());
    }

    @Test
    void shouldBuildMonthDetailMatchingTheIndividualGetters() {
        manager.pullTemplatesIntoMonth(EXPENSE_MONTH, List.of(RENT, ETF));
        manager.addIncome(WAGE_INCOME);
        manager.addPayment(new Payment(null, "Lunch", FOOD, DAILY, BigDecimal.valueOf(20.5), PAYMENT_DATE));
        manager.adjustBudget(EXPENSE_MONTH, LEISURE, BigDecimal.valueOf(150));

        MonthDetail detail = manager.getMonthDetail(EXPENSE_MONTH).orElseThrow();

        assertThat(detail.expense().getYearMonth()).isEqualTo(EXPENSE_MONTH);
        assertThat(detail.expense().getStatistics().getCashTotal()).isEqualByComparingTo(WAGE_INCOME.value());
        assertThat(detail.pendingPayments()).extracting(PendingPaymentEntity::getName).containsExactlyInAnyOrder("Rent", "ETF");
        assertThat(detail.totalPendingPayments()).isEqualByComparingTo("1100");
        assertThat(detail.fixedBudget()).isEqualByComparingTo(manager.getFixedBudget(EXPENSE_MONTH));
        assertThat(detail.leisureBudget()).isEqualByComparingTo("150");
        assertThat(detail.savingBudget()).isEqualByComparingTo(manager.getSavingBudget(EXPENSE_MONTH));
        assertThat(detail.projectedSpending()).isEqualByComparingTo(manager.getProjectedSpending(EXPENSE_MONTH));
        assertThat(detail.projectedCashLeft()).isEqualByComparingTo(WAGE_INCOME.value().subtract(detail.projectedSpending()));
    }

    @Test
    void shouldReturnNoMonthDetailForUnknownMonth() {
        assertThat(manager.getMonthDetail(NEXT_MONTH)).isEmpty();
    }

    @Test
    void shouldAddPaymentToExpense() {
        Payment payment = new Payment(null, FOOD, FOOD, FIXED, BigDecimal.valueOf(11.3), PAYMENT_DATE);

        manager.addPayment(payment);

        assertThat(manager.getExpense(EXPENSE_MONTH).getPayments().get(PAYMENT_DATE))
                .anyMatch(p -> ((Payment) p).description().equals(payment.description())
                        && ((Payment) p).amount().equals(payment.amount()));
        assertThat(manager.getExpense(EXPENSE_MONTH).getStatistics().getCashLeft()).isEqualByComparingTo(payment.amount().negate());
        assertThat(manager.getExpense(EXPENSE_MONTH).getStatistics().getFixedExpenseTotal()).isEqualByComparingTo(payment.amount());
    }

    @Test
    void shouldNotAddPaymentToFixedExpense() {
        Payment payment = new Payment(null, FOOD, MEDIA, LEISURE, BigDecimal.valueOf(11.3), PAYMENT_DATE);

        manager.addPayment(payment);

        assertThat(manager.getExpense(EXPENSE_MONTH).getPayments().get(PAYMENT_DATE))
                .anyMatch(p -> ((Payment) p).description().equals(payment.description())
                        && ((Payment) p).amount().equals(payment.amount()));
        assertThat(manager.getExpense(EXPENSE_MONTH).getStatistics().getCashLeft()).isEqualByComparingTo(payment.amount().negate());
        assertThat(manager.getExpense(EXPENSE_MONTH).getStatistics().getFixedExpenseTotal()).isZero();
    }

    @Test
    void shouldNotAddPaymentToNonExistentExpenseDay() {
        Payment payment = new Payment(null, FOOD, FOOD, DAILY, BigDecimal.valueOf(11.3), PAYMENT_DATE.minusDays(100));

        assertThrows(IllegalArgumentException.class, () -> manager.addPayment(payment));
    }

    @Test
    void shouldCorrectlyAddIncomeToExpense() {
        MonthlyExpenseEntity monthlyExpenseEntity = manager.addIncome(WAGE_INCOME);

        assertThat(monthlyExpenseEntity).isNotNull();
        assertThat(YearMonth.of(monthlyExpenseEntity.getYear(), monthlyExpenseEntity.getMonth())).isEqualTo(EXPENSE_MONTH);
        assertThat(manager.getExpense(EXPENSE_MONTH).getIncomes())
                .anyMatch(i -> ((Income) i).source().equals(WAGE_INCOME.source())
                        && ((Income) i).date().equals(WAGE_INCOME.date())
                        && ((Income) i).value().compareTo(WAGE_INCOME.value()) == 0);
        assertThat(manager.getExpense(EXPENSE_MONTH).getStatistics().getCashTotal()).isEqualByComparingTo(WAGE_INCOME.value());
        assertThat(manager.getExpense(EXPENSE_MONTH).getStatistics().getCashLeft()).isEqualByComparingTo(WAGE_INCOME.value());
    }

    @Test
    void shouldNotAddIncomeToNonExistentExpense() {
        assertThrows(IllegalArgumentException.class, () -> manager.addIncome(INVALID_INCOME));
    }

    @Test
    void shouldPersistResolvedEndDateWhenNoneProvided() {
        // START_DATE 2025-05-27 with null end date auto-resolves to 2025-06-27
        assertThat(manager.getExpense(EXPENSE_MONTH).getEndDate()).isEqualTo(LocalDate.of(2025, Month.JUNE, 27));
    }

    @Test
    void shouldAddPaymentOnStartDateBoundary() {
        Payment payment = new Payment(null, FOOD, FOOD, FIXED, BigDecimal.valueOf(5.0), START_DATE);

        manager.addPayment(payment);

        assertThat(manager.getExpense(EXPENSE_MONTH).getPayments().get(START_DATE))
                .anyMatch(p -> ((Payment) p).description().equals(FOOD));
    }

    @Test
    void shouldAddPaymentOnEndDateBoundary() {
        LocalDate endDate = LocalDate.of(2025, Month.JUNE, 27);
        Payment payment = new Payment(null, FOOD, FOOD, FIXED, BigDecimal.valueOf(5.0), endDate);

        manager.addPayment(payment);

        assertThat(manager.getExpense(EXPENSE_MONTH).getPayments().get(endDate))
                .anyMatch(p -> ((Payment) p).description().equals(FOOD));
    }

    @Test
    void shouldCreateMonthNotDone() {
        assertThat(manager.getExpense(EXPENSE_MONTH).isDone()).isFalse();
    }

    @Test
    void shouldMarkMonthAsDone() {
        manager.toggleMonthDone(EXPENSE_MONTH);

        assertThat(manager.getExpense(EXPENSE_MONTH).isDone()).isTrue();
    }

    @Test
    void shouldReopenMonthWhenToggledTwice() {
        manager.toggleMonthDone(EXPENSE_MONTH);
        manager.toggleMonthDone(EXPENSE_MONTH);

        assertThat(manager.getExpense(EXPENSE_MONTH).isDone()).isFalse();
    }

    @Test
    void shouldExposeDoneFlagInExpensesOverview() {
        manager.toggleMonthDone(EXPENSE_MONTH);

        assertThat(manager.getMonthSummaries()).singleElement().extracting(MonthSummary::done).isEqualTo(true);
    }

    @Test
    void shouldRejectTogglingNonExistentMonth() {
        YearMonth missing = YearMonth.of(2030, Month.JANUARY);

        assertThrows(IllegalArgumentException.class, () -> manager.toggleMonthDone(missing));
    }

    @Test
    void shouldRenameMonthWhenEditing() {
        manager.editMonth(EXPENSE_MONTH, "Holiday month", START_DATE, null);

        assertThat(manager.getExpense(EXPENSE_MONTH).getExpenseName()).isEqualTo("Holiday month");
    }

    @Test
    void shouldTrimMonthNameWhenEditing() {
        manager.editMonth(EXPENSE_MONTH, "  Holiday month  ", START_DATE, null);

        assertThat(manager.getExpense(EXPENSE_MONTH).getExpenseName()).isEqualTo("Holiday month");
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = "   ")
    void shouldRejectBlankMonthNameAndKeepOriginal(String blankName) {
        assertThrows(IllegalArgumentException.class, () -> manager.editMonth(EXPENSE_MONTH, blankName, START_DATE, null));

        assertThat(manager.getExpense(EXPENSE_MONTH).getExpenseName()).isEqualTo(EXPENSE_MONTH_NAME);
    }

    @Test
    void shouldRenameAndChangeDatesTogether() {
        LocalDate newStart = START_DATE.plusDays(1);

        manager.editMonth(EXPENSE_MONTH, "Shifted", newStart, null);

        assertThat(manager.getExpense(EXPENSE_MONTH).getExpenseName()).isEqualTo("Shifted");
        assertThat(manager.getExpense(EXPENSE_MONTH).getStartDate()).isEqualTo(newStart);
    }

    @Test
    void shouldProjectFullDailyAllocationForFreshMonth() {
        assertThat(manager.getProjectedSpending(EXPENSE_MONTH)).isEqualByComparingTo(DailyStatistics.totalAllocation(START_DATE, END_DATE));
    }

    @Test
    void shouldProjectBudgetWhenUnderSpent() {
        manager.adjustBudget(EXPENSE_MONTH, FIXED, BigDecimal.valueOf(300));
        manager.addPayment(new Payment(null, FOOD, FOOD, FIXED, BigDecimal.valueOf(100), PAYMENT_DATE));

        assertThat(manager.getProjectedSpending(EXPENSE_MONTH)).isEqualByComparingTo(BigDecimal.valueOf(300).add(fullDailyAllocation()));
    }

    @Test
    void shouldProjectSpentWhenOverSpent() {
        manager.adjustBudget(EXPENSE_MONTH, FIXED, BigDecimal.valueOf(300));
        manager.addPayment(new Payment(null, FOOD, FOOD, FIXED, BigDecimal.valueOf(400), PAYMENT_DATE));

        assertThat(manager.getProjectedSpending(EXPENSE_MONTH)).isEqualByComparingTo(BigDecimal.valueOf(400).add(fullDailyAllocation()));
    }

    @Test
    void shouldProjectActualDailySpendForDoneDay() {
        manager.addPayment(new Payment(null, FOOD, FOOD, DAILY, BigDecimal.valueOf(4), PAYMENT_DATE));
        manager.toggleDayDone(PAYMENT_DATE);

        BigDecimal unusedAllocation = DailyStatistics.allocationFor(PAYMENT_DATE).subtract(BigDecimal.valueOf(4));
        assertThat(manager.getProjectedSpending(EXPENSE_MONTH)).isEqualByComparingTo(fullDailyAllocation().subtract(unusedAllocation));
    }

    @Test
    void shouldConvergeToActualCashLeftWhenBudgetsSpentAndAllDaysDone() {
        manager.addIncome(WAGE_INCOME);
        manager.adjustBudget(EXPENSE_MONTH, FIXED, BigDecimal.valueOf(300));
        manager.addPayment(new Payment(null, FOOD, FOOD, FIXED, BigDecimal.valueOf(300), PAYMENT_DATE));
        manager.addPayment(new Payment(null, FOOD, FOOD, DAILY, BigDecimal.valueOf(25), PAYMENT_DATE));
        for (LocalDate day = START_DATE; !day.isAfter(END_DATE); day = day.plusDays(1)) {
            manager.toggleDayDone(day);
        }

        var statistics = manager.getExpense(EXPENSE_MONTH).getStatistics();
        BigDecimal projectedCashLeft = statistics.getCashTotal().subtract(manager.getProjectedSpending(EXPENSE_MONTH));

        assertThat(projectedCashLeft).isEqualByComparingTo(statistics.getCashLeft());
    }

    private static BigDecimal fullDailyAllocation() {
        return DailyStatistics.totalAllocation(START_DATE, END_DATE);
    }

    @ParameterizedTest
    @MethodSource("monthMutations")
    void shouldRejectChangesWhileMonthIsDone(Consumer<ExpenseManager> mutation) {
        manager.toggleMonthDone(EXPENSE_MONTH);

        assertThatThrownBy(() -> mutation.accept(manager)).isInstanceOf(MonthClosedException.class);
    }

    @Test
    void shouldAcceptChangesAfterMonthIsReopened() {
        manager.toggleMonthDone(EXPENSE_MONTH);
        manager.toggleMonthDone(EXPENSE_MONTH);

        manager.addPayment(new Payment(null, FOOD, FOOD, FIXED, BigDecimal.valueOf(5.0), PAYMENT_DATE));

        assertThat(manager.getExpense(EXPENSE_MONTH).getStatistics().getFixedExpenseTotal()).isEqualByComparingTo(BigDecimal.valueOf(5.0));
    }

    @Test
    void shouldRemoveStoredPaymentMatchingAllFields() {
        Payment payment = new Payment(11L, FOOD, FOOD, FIXED, BigDecimal.valueOf(11.3), PAYMENT_DATE);
        manager.addPayment(payment);

        manager.removePayment(payment);

        assertThat(manager.getExpense(EXPENSE_MONTH).getPayments().get(PAYMENT_DATE)).isEmpty();
        assertThat(manager.getExpense(EXPENSE_MONTH).getStatistics().getFixedExpenseTotal()).isZero();
    }

    @Test
    void shouldRejectRemovingPaymentThatDoesNotMatchAnyStoredPayment() {
        manager.addPayment(new Payment(null, FOOD, FOOD, FIXED, BigDecimal.valueOf(11.3), PAYMENT_DATE));
        Payment differentAmount = new Payment(null, FOOD, FOOD, FIXED, BigDecimal.valueOf(12.0), PAYMENT_DATE);

        assertThatThrownBy(() -> manager.removePayment(differentAmount)).isInstanceOf(IllegalArgumentException.class);
        assertThat(manager.getExpense(EXPENSE_MONTH).getStatistics().getFixedExpenseTotal()).isEqualByComparingTo(BigDecimal.valueOf(11.3));
    }

    @Test
    void shouldRejectCreatingMonthOverlappingExistingMonth() {
        LocalDate overlappingStart = END_DATE.minusDays(5);
        LocalDate overlappingEnd = END_DATE.plusDays(25);

        assertThatThrownBy(() -> manager.addNewMonthlyExpense(null, overlappingStart, overlappingEnd, List.of()))
                .isInstanceOf(IllegalArgumentException.class);
        assertThat(manager.getMonthSummaries()).extracting(MonthSummary::yearMonth).containsExactly(EXPENSE_MONTH);
    }

    @Test
    void shouldRejectEditingMonthIntoNeighbouringMonth() {
        manager.addNewMonthlyExpense(null, NEXT_START_DATE, null, List.of());
        LocalDate overlappingEnd = NEXT_START_DATE.plusDays(5);

        assertThatThrownBy(() -> manager.editMonth(EXPENSE_MONTH, EXPENSE_MONTH_NAME, START_DATE, overlappingEnd))
                .isInstanceOf(IllegalArgumentException.class);
        assertThat(manager.getExpense(EXPENSE_MONTH).getEndDate()).isEqualTo(END_DATE);
    }

    @Test
    void shouldAllowEditingMonthWithinItsOwnRange() {
        manager.addNewMonthlyExpense(null, NEXT_START_DATE, null, List.of());

        manager.editMonth(EXPENSE_MONTH, EXPENSE_MONTH_NAME, START_DATE.plusDays(1), END_DATE);

        assertThat(manager.getExpense(EXPENSE_MONTH).getStartDate()).isEqualTo(START_DATE.plusDays(1));
    }

    @Test
    void shouldRejectEditingIncomeDateOutsideMonth() {
        Long incomeId = storedIncomeId();
        LocalDate outside = END_DATE.plusDays(1);

        String source = WAGE_INCOME.source();
        BigDecimal value = WAGE_INCOME.value();
        assertThatThrownBy(() -> manager.editIncome(incomeId, source, outside, value))
                .isInstanceOf(IllegalArgumentException.class);
        assertThat(manager.getExpense(EXPENSE_MONTH).getIncomes())
                .extracting(income -> ((Income) income).date())
                .containsExactly(WAGE_INCOME.date());
    }

    @Test
    void shouldRejectEditingMonthDatesThatWouldLeaveIncomeOutside() {
        manager.addIncome(WAGE_INCOME);
        LocalDate startAfterIncome = WAGE_INCOME.date().plusDays(1);

        assertThatThrownBy(() -> manager.editMonth(EXPENSE_MONTH, EXPENSE_MONTH_NAME, startAfterIncome, END_DATE))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("income");
        assertThat(manager.getExpense(EXPENSE_MONTH).getStartDate()).isEqualTo(START_DATE);
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"-1", "-0.01"})
    void shouldRejectEditingPaymentToInvalidAmount(BigDecimal amount) {
        manager.addPayment(new Payment(null, FOOD, FOOD, FIXED, BigDecimal.valueOf(11.3), PAYMENT_DATE));
        Long paymentId = ((Payment) manager.getExpense(EXPENSE_MONTH).getPayments().get(PAYMENT_DATE).getFirst()).id();

        assertThatThrownBy(() -> manager.editPayment(paymentId, FOOD, PAYMENT_DATE, amount, FIXED, FOOD)).isInstanceOf(
                IllegalArgumentException.class);
        assertThat(manager.getExpense(EXPENSE_MONTH).getStatistics().getFixedExpenseTotal()).isEqualByComparingTo(BigDecimal.valueOf(11.3));
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"-1", "-0.01"})
    void shouldRejectPayingPendingPaymentWithInvalidAmount(BigDecimal amount) {
        manager.pullTemplatesIntoMonth(EXPENSE_MONTH, List.of(RENT));
        Long pendingId = manager.getPendingPayments(EXPENSE_MONTH).getFirst().getId();

        assertThatThrownBy(() -> manager.payPendingPayment(pendingId, PAYMENT_DATE, amount)).isInstanceOf(IllegalArgumentException.class);
        assertThat(manager.getPendingPayments(EXPENSE_MONTH)).extracting(PendingPaymentEntity::getId).containsExactly(pendingId);
        assertThat(manager.getExpense(EXPENSE_MONTH).getStatistics().getFixedExpenseTotal()).isZero();
    }

    @Test
    void shouldEditSavingNameAndPercentage() {
        manager.addSaving(EXPENSE_MONTH, "Emergency", 60d);
        Long savingId = savingIdNamed("Emergency");

        manager.editSaving(savingId, "Holiday", 50d);

        assertThat(manager.getExpense(EXPENSE_MONTH).getStatistics().getSavings())
                .filteredOn(s -> s.getId() != null && s.getId().equals(savingId))
                .singleElement()
                .satisfies(s -> {
                    assertThat(s.getName()).isEqualTo("Holiday");
                    assertThat(s.getPercentage()).isEqualTo(50d);
                });
    }

    @Test
    void shouldRejectEditingUnknownSaving() {
        assertThatThrownBy(() -> manager.editSaving(999_999L, "Holiday", 20))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Saving not found");
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = "   ")
    void shouldRejectEditingPaymentToBlankDescriptionAndKeepStoredPayment(String description) {
        Long paymentId = storedPaymentId();

        assertThatThrownBy(() -> manager.editPayment(paymentId, description, PAYMENT_DATE, BigDecimal.valueOf(11.3), FIXED, FOOD))
                .isInstanceOf(IllegalArgumentException.class);
        assertThat(storedPayment().description()).isEqualTo(FOOD);
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = "   ")
    void shouldRejectEditingPaymentToBlankCategoryAndKeepStoredPayment(String category) {
        Long paymentId = storedPaymentId();

        assertThatThrownBy(() -> manager.editPayment(paymentId, FOOD, PAYMENT_DATE, BigDecimal.valueOf(11.3), FIXED, category))
                .isInstanceOf(IllegalArgumentException.class);
        assertThat(storedPayment().category()).isEqualTo(FOOD);
    }

    @Test
    void shouldRejectEditingPaymentDescriptionLongerThan255Characters() {
        Long paymentId = storedPaymentId();
        String description = "a".repeat(256);

        assertThatThrownBy(() -> manager.editPayment(paymentId, description, PAYMENT_DATE, BigDecimal.valueOf(11.3), FIXED, FOOD))
                .isInstanceOf(IllegalArgumentException.class);
        assertThat(storedPayment().description()).isEqualTo(FOOD);
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = "   ")
    void shouldRejectEditingIncomeToBlankSourceAndKeepStoredIncome(String source) {
        Long incomeId = storedIncomeId();

        assertThatThrownBy(() -> manager.editIncome(incomeId, source, WAGE_INCOME.date(), WAGE_INCOME.value()))
                .isInstanceOf(IllegalArgumentException.class);
        assertThat(manager.getExpense(EXPENSE_MONTH).getIncomes())
                .extracting(income -> ((Income) income).source())
                .containsExactly(WAGE_INCOME.source());
    }

    @Test
    void shouldRejectRenamingMonthToMoreThan255CharactersAndKeepOriginal() {
        String longName = "a".repeat(256);

        assertThatThrownBy(() -> manager.editMonth(EXPENSE_MONTH, longName, START_DATE, null)).isInstanceOf(IllegalArgumentException.class);
        assertThat(manager.getExpense(EXPENSE_MONTH).getExpenseName()).isEqualTo(EXPENSE_MONTH_NAME);
    }

    @Test
    void shouldRemovePaymentById() {
        Long paymentId = storedPaymentId();

        manager.removePaymentById(paymentId);

        assertThat(manager.getExpense(EXPENSE_MONTH).getPayments().get(PAYMENT_DATE)).isEmpty();
    }

    @Test
    void shouldRejectRemovingUnknownPaymentById() {
        assertThatThrownBy(() -> manager.removePaymentById(999_999L))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Payment not found");
    }

    @ParameterizedTest
    @ValueSource(doubles = {-1.0, Double.NaN, Double.POSITIVE_INFINITY})
    void shouldRejectAddingSavingWithInvalidPercentage(double percentage) {
        assertThatThrownBy(() -> manager.addSaving(EXPENSE_MONTH, "Emergency", percentage)).isInstanceOf(IllegalArgumentException.class);
        assertThat(manager.getExpense(EXPENSE_MONTH).getStatistics().getSavings()).extracting(Saving::getName).containsExactly("Unallocated");
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = "   ")
    void shouldRejectAddingSavingWithBlankName(String name) {
        assertThatThrownBy(() -> manager.addSaving(EXPENSE_MONTH, name, 10)).isInstanceOf(IllegalArgumentException.class);
    }

    @ParameterizedTest
    @ValueSource(doubles = {-1.0, Double.NaN, Double.POSITIVE_INFINITY})
    void shouldRejectEditingSavingToInvalidPercentageAndKeepPrevious(double percentage) {
        manager.addSaving(EXPENSE_MONTH, "Emergency", 10);
        Long savingId = savingIdNamed("Emergency");

        assertThatThrownBy(() -> manager.editSaving(savingId, "Emergency", percentage)).isInstanceOf(IllegalArgumentException.class);
        assertThat(savingNamed("Emergency").getPercentage()).isEqualTo(10.0);
    }

    @Test
    void shouldRejectEditingSavingSoSharesExceed100Percent() {
        manager.addSaving(EXPENSE_MONTH, "Emergency", 60);
        manager.addSaving(EXPENSE_MONTH, "Holiday", 30);
        Long holidayId = savingIdNamed("Holiday");

        assertThatThrownBy(() -> manager.editSaving(holidayId, "Holiday", 50)).isInstanceOf(IllegalArgumentException.class);
        assertThat(savingNamed("Holiday").getPercentage()).isEqualTo(30.0);
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = "   ")
    void shouldRejectEditingSavingToBlankNameAndKeepPrevious(String name) {
        manager.addSaving(EXPENSE_MONTH, "Emergency", 10);
        Long savingId = savingIdNamed("Emergency");

        assertThatThrownBy(() -> manager.editSaving(savingId, name, 10)).isInstanceOf(IllegalArgumentException.class);
        assertThat(savingNamed("Emergency").getPercentage()).isEqualTo(10.0);
    }

    @Test
    void shouldRejectCreatingMonthWithNameLongerThan255Characters() {
        String name = "a".repeat(256);

        assertThatThrownBy(() -> manager.addNewMonthlyExpense(name, NEXT_START_DATE, null, List.of())).isInstanceOf(IllegalArgumentException.class);
        assertThat(manager.getMonthSummaries()).extracting(MonthSummary::yearMonth).containsExactly(EXPENSE_MONTH);
    }

    @Test
    void shouldCreateMonthWithCustomName() {
        manager.addNewMonthlyExpense("Summer", NEXT_START_DATE, null, List.of());

        assertThat(manager.getExpense(NEXT_MONTH).getExpenseName()).isEqualTo("Summer");
    }

    @Test
    void shouldCreateMonthWithDefaultNameWhenNameIsBlank() {
        manager.addNewMonthlyExpense("", NEXT_START_DATE, null, List.of());

        assertThat(manager.getExpense(NEXT_MONTH).getExpenseName()).isEqualTo("July 2025");
    }

    @Test
    void shouldRemoveIncomeById() {
        Long incomeId = storedIncomeId();

        manager.removeIncomeById(incomeId);

        assertThat(manager.getExpense(EXPENSE_MONTH).getIncomes()).isEmpty();
    }

    @Test
    void shouldRemoveSavingById() {
        manager.addSaving(EXPENSE_MONTH, "Emergency", 10);
        Long savingId = savingIdNamed("Emergency");

        manager.removeSavingById(savingId);

        assertThat(manager.getExpense(EXPENSE_MONTH).getStatistics().getSavings()).extracting(Saving::getName).containsExactly("Unallocated");
    }

    @Test
    void shouldSkipPendingPaymentAndLowerBudget() {
        manager.pullTemplatesIntoMonth(EXPENSE_MONTH, List.of(RENT));
        Long pendingId = manager.getPendingPayments(EXPENSE_MONTH).getFirst().getId();

        manager.removePendingPayment(pendingId);

        assertThat(manager.getPendingPayments(EXPENSE_MONTH)).isEmpty();
        assertThat(manager.getFixedBudget(EXPENSE_MONTH)).isZero();
    }

    @Test
    void shouldRejectSkippingPendingPaymentAfterBudgetOverwrite() {
        manager.pullTemplatesIntoMonth(EXPENSE_MONTH, List.of(RENT));
        manager.adjustBudget(EXPENSE_MONTH, FIXED, BigDecimal.valueOf(100));
        Long pendingId = manager.getPendingPayments(EXPENSE_MONTH).getFirst().getId();

        assertThatThrownBy(() -> manager.removePendingPayment(pendingId))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("negative");
        assertThat(manager.getPendingPayments(EXPENSE_MONTH)).hasSize(1);
        assertThat(manager.getFixedBudget(EXPENSE_MONTH)).isEqualByComparingTo(BigDecimal.valueOf(100));
    }

    @Test
    void shouldAllowPullingTheSameTemplateTwice() {
        manager.pullTemplatesIntoMonth(EXPENSE_MONTH, List.of(RENT));
        manager.pullTemplatesIntoMonth(EXPENSE_MONTH, List.of(RENT));

        assertThat(manager.getPendingPayments(EXPENSE_MONTH)).extracting(PendingPaymentEntity::getName).containsExactly("Rent", "Rent");
        assertThat(manager.getFixedBudget(EXPENSE_MONTH)).isEqualByComparingTo(BigDecimal.valueOf(1800));
    }

    @ParameterizedTest
    @MethodSource("unknownIdLookups")
    void shouldRejectUnknownChildId(Consumer<ExpenseManager> lookup) {
        assertThatThrownBy(() -> lookup.accept(manager))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("not found");
    }

    private static Stream<Named<Consumer<ExpenseManager>>> unknownIdLookups() {
        long unknownId = 999_999L;
        return Stream.of(
                Named.of("editPayment", m -> m.editPayment(unknownId, FOOD, PAYMENT_DATE, BigDecimal.valueOf(1), FIXED, FOOD)),
                Named.of("removeIncomeById", m -> m.removeIncomeById(unknownId)),
                Named.of("editIncome", m -> m.editIncome(unknownId, "Wage", PAYMENT_DATE, BigDecimal.valueOf(1))),
                Named.of("removeSavingById", m -> m.removeSavingById(unknownId)),
                Named.of("payPendingPayment", m -> m.payPendingPayment(unknownId, PAYMENT_DATE, BigDecimal.valueOf(1))),
                Named.of("removePendingPayment", m -> m.removePendingPayment(unknownId)));
    }

    private Long storedPaymentId() {
        manager.addPayment(new Payment(null, FOOD, FOOD, FIXED, BigDecimal.valueOf(11.3), PAYMENT_DATE));
        return storedPayment().id();
    }

    private Payment storedPayment() {
        return (Payment) manager.getExpense(EXPENSE_MONTH).getPayments().get(PAYMENT_DATE).getFirst();
    }

    private Long storedIncomeId() {
        manager.addIncome(WAGE_INCOME);
        return ((Income) manager.getExpense(EXPENSE_MONTH).getIncomes().getFirst()).id();
    }

    private Saving savingNamed(String name) {
        return manager.getExpense(EXPENSE_MONTH).getStatistics().getSavings().stream()
                .filter(s -> name.equals(s.getName()))
                .findFirst()
                .orElseThrow();
    }

    private Long savingIdNamed(String name) {
        return manager.getExpense(EXPENSE_MONTH).getStatistics().getSavings().stream()
                .filter(s -> name.equals(s.getName()))
                .findFirst()
                .orElseThrow()
                .getId();
    }

    @Test
    void shouldCreateMonthWithTemplatesAsPendingPaymentsAndBudgets() {
        manager.addNewMonthlyExpense(null, NEXT_START_DATE, null, List.of(RENT, ETF));

        assertThat(manager.getPendingPayments(NEXT_MONTH)).extracting(PendingPaymentEntity::getName).containsExactlyInAnyOrder("Rent", "ETF");
        assertThat(manager.getFixedBudget(NEXT_MONTH)).isEqualByComparingTo(BigDecimal.valueOf(900));
        assertThat(manager.getSavingBudget(NEXT_MONTH)).isEqualByComparingTo(BigDecimal.valueOf(200));
    }

    @Test
    void shouldNotCreateMonthWhenDailyTemplateIsSelected() {
        List<RecurringPaymentTemplate> templates = List.of(RENT, LUNCH);

        assertThatThrownBy(() -> manager.addNewMonthlyExpense(null, NEXT_START_DATE, null, templates))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Lunch");
        assertThat(manager.getMonthSummaries()).extracting(MonthSummary::yearMonth).containsExactly(EXPENSE_MONTH);
    }

    @Test
    void shouldNotPullAnyTemplateWhenDailyTemplateIsSelected() {
        List<RecurringPaymentTemplate> templates = List.of(RENT, LUNCH, ETF);

        assertThatThrownBy(() -> manager.pullTemplatesIntoMonth(EXPENSE_MONTH, templates)).isInstanceOf(IllegalArgumentException.class);
        assertThat(manager.getPendingPayments(EXPENSE_MONTH)).isEmpty();
        assertThat(manager.getFixedBudget(EXPENSE_MONTH)).isZero();
        assertThat(manager.getSavingBudget(EXPENSE_MONTH)).isZero();
    }

    private static Stream<Named<Consumer<ExpenseManager>>> monthMutations() {
        return Stream.of(
                Named.of("addPayment", m -> m.addPayment(new Payment(null, FOOD, FOOD, FIXED, BigDecimal.valueOf(5.0), PAYMENT_DATE))),
                Named.of("addIncome", m -> m.addIncome(WAGE_INCOME)),
                Named.of("toggleDayDone", m -> m.toggleDayDone(PAYMENT_DATE)),
                Named.of("addSaving", m -> m.addSaving(EXPENSE_MONTH, "Emergency", 10)),
                Named.of("adjustBudget", m -> m.adjustBudget(EXPENSE_MONTH, FIXED, BigDecimal.valueOf(100))),
                Named.of("pullTemplatesIntoMonth", m -> m.pullTemplatesIntoMonth(EXPENSE_MONTH, List.of())),
                Named.of("editMonth", m -> m.editMonth(EXPENSE_MONTH, EXPENSE_MONTH_NAME, START_DATE, null)));
    }

    @Test
    void shouldRejectEditingMonthWhenPaymentFallsOutsideNewRange() {
        manager.addPayment(new Payment(null, FOOD, FOOD, FIXED, BigDecimal.valueOf(10), PAYMENT_DATE));

        assertThatThrownBy(() -> manager.editMonth(EXPENSE_MONTH, EXPENSE_MONTH_NAME, PAYMENT_DATE.plusDays(1), END_DATE))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("payment");
        assertThat(manager.getExpense(EXPENSE_MONTH).getStartDate()).isEqualTo(START_DATE);
        assertThat(manager.getExpense(EXPENSE_MONTH).getPayments().get(PAYMENT_DATE)).hasSize(1);
    }

    @Test
    void shouldRejectCreatingDuplicateMonth() {
        assertThatThrownBy(() -> manager.addNewMonthlyExpense(null, START_DATE, END_DATE, List.of()))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("already exists");
        assertThat(manager.getMonthSummaries()).extracting(MonthSummary::yearMonth).containsExactly(EXPENSE_MONTH);
    }

    @Test
    void shouldDeleteExistingMonth() {
        assertThat(manager.deleteMonthlyExpense(EXPENSE_MONTH)).isTrue();

        assertThat(manager.getExpense(EXPENSE_MONTH)).isNull();
        assertThat(manager.getMonthSummaries()).isEmpty();
    }

    @Test
    void shouldReturnFalseWhenDeletingUnknownMonth() {
        YearMonth unknownMonth = YearMonth.of(2030, Month.JANUARY);

        assertThat(manager.deleteMonthlyExpense(unknownMonth)).isFalse();
        assertThat(manager.getExpense(EXPENSE_MONTH)).isNotNull();
    }

    @Test
    void shouldEditPaymentByIdOnEndDateBoundary() {
        Long paymentId = storedPaymentId();

        manager.editPayment(paymentId, "Updated", END_DATE, BigDecimal.valueOf(20), LEISURE, MEDIA);

        Payment payment = (Payment) manager.getExpense(EXPENSE_MONTH).getPayments().get(END_DATE).getFirst();
        assertThat(payment.description()).isEqualTo("Updated");
        assertThat(payment.category()).isEqualTo(MEDIA);
        assertThat(payment.type()).isEqualTo(LEISURE);
        assertThat(payment.amount()).isEqualByComparingTo(BigDecimal.valueOf(20));
        assertThat(manager.getExpense(EXPENSE_MONTH).getStatistics().getFixedExpenseTotal()).isZero();
        assertThat(manager.getExpense(EXPENSE_MONTH).getStatistics().getLeisureExpenseTotal()).isEqualByComparingTo(BigDecimal.valueOf(20));
    }

    @Test
    void shouldEditIncomeByIdOnStartDateBoundary() {
        Long incomeId = storedIncomeId();

        manager.editIncome(incomeId, "Updated wage", START_DATE, BigDecimal.valueOf(1500));

        Income income = (Income) manager.getExpense(EXPENSE_MONTH).getIncomes().getFirst();
        assertThat(income.source()).isEqualTo("Updated wage");
        assertThat(income.date()).isEqualTo(START_DATE);
        assertThat(income.value()).isEqualByComparingTo(BigDecimal.valueOf(1500));
        assertThat(manager.getExpense(EXPENSE_MONTH).getStatistics().getCashTotal()).isEqualByComparingTo(BigDecimal.valueOf(1500));
    }

    @Test
    void shouldRemoveIncomeByMatchingFields() {
        manager.addIncome(WAGE_INCOME);

        manager.removeIncome(new Income(null, WAGE_INCOME.source(), WAGE_INCOME.date(), WAGE_INCOME.value()));

        assertThat(manager.getExpense(EXPENSE_MONTH).getIncomes()).isEmpty();
        assertThat(manager.getExpense(EXPENSE_MONTH).getStatistics().getCashTotal()).isZero();
    }

    @Test
    void shouldRejectByIdMutationsWhileMonthIsDone() {
        Long paymentId = storedPaymentId();
        Long incomeId = storedIncomeId();
        manager.addSaving(EXPENSE_MONTH, "Emergency", 10);
        Long savingId = savingIdNamed("Emergency");
        manager.pullTemplatesIntoMonth(EXPENSE_MONTH, List.of(RENT));
        Long pendingId = manager.getPendingPayments(EXPENSE_MONTH).getFirst().getId();
        manager.toggleMonthDone(EXPENSE_MONTH);

        assertThatThrownBy(() -> manager.editPayment(paymentId, "Updated", PAYMENT_DATE, BigDecimal.valueOf(20), FIXED, FOOD))
                .isInstanceOf(MonthClosedException.class);
        assertThatThrownBy(() -> manager.removePaymentById(paymentId)).isInstanceOf(MonthClosedException.class);
        assertThatThrownBy(() -> manager.editIncome(incomeId, "Updated", PAYMENT_DATE, BigDecimal.valueOf(20))).isInstanceOf(
                MonthClosedException.class);
        assertThatThrownBy(() -> manager.removeIncomeById(incomeId)).isInstanceOf(MonthClosedException.class);
        assertThatThrownBy(() -> manager.editSaving(savingId, "Updated", 20.0)).isInstanceOf(MonthClosedException.class);
        assertThatThrownBy(() -> manager.removeSavingById(savingId)).isInstanceOf(MonthClosedException.class);
        assertThatThrownBy(() -> manager.payPendingPayment(pendingId, PAYMENT_DATE, BigDecimal.valueOf(20))).isInstanceOf(MonthClosedException.class);
        assertThatThrownBy(() -> manager.removePendingPayment(pendingId)).isInstanceOf(MonthClosedException.class);
    }

    @Test
    void shouldPersistDayDoneStateWhenMarkedAndUnmarked() {
        manager.toggleDayDone(PAYMENT_DATE);
        assertThat(manager.getExpense(EXPENSE_MONTH).getStatistics().getDailyPayments().get(PAYMENT_DATE).isDayDone()).isTrue();

        manager.toggleDayDone(PAYMENT_DATE);
        assertThat(manager.getExpense(EXPENSE_MONTH).getStatistics().getDailyPayments().get(PAYMENT_DATE).isDayDone()).isFalse();
    }

    @Test
    void shouldAddSavingAndCalculateItsValue() {
        manager.addIncome(WAGE_INCOME);

        manager.addSaving(EXPENSE_MONTH, "Emergency", 25.0);

        assertThat(savingNamed("Emergency").getPercentage()).isEqualTo(25.0);
        assertThat(savingNamed("Emergency").getValue()).isEqualByComparingTo(BigDecimal.valueOf(280.5));
        assertThat(savingNamed("Unallocated").getPercentage()).isEqualTo(75.0);
    }

    @Test
    void shouldRejectAddingSavingWhenSharesExceed100Percent() {
        manager.addSaving(EXPENSE_MONTH, "Emergency", 60.0);

        assertThatThrownBy(() -> manager.addSaving(EXPENSE_MONTH, "Holiday", 50.0))
                .isInstanceOf(IllegalArgumentException.class);
        assertThat(manager.getExpense(EXPENSE_MONTH).getStatistics().getSavings()).extracting(Saving::getName)
                .containsExactlyInAnyOrder("Emergency", "Unallocated");
        assertThat(savingNamed("Unallocated").getPercentage()).isEqualTo(40.0);
    }

    @Test
    void shouldRemoveSavingAndRestoreUnallocatedValue() {
        manager.addIncome(WAGE_INCOME);
        manager.addSaving(EXPENSE_MONTH, "Emergency", 25.0);
        Long savingId = savingIdNamed("Emergency");

        manager.removeSavingById(savingId);

        assertThat(manager.getExpense(EXPENSE_MONTH).getStatistics().getSavings()).extracting(Saving::getName)
                .containsExactly("Unallocated");
        assertThat(savingNamed("Unallocated").getPercentage()).isEqualTo(100.0);
        assertThat(savingNamed("Unallocated").getValue()).isEqualByComparingTo(WAGE_INCOME.value());
    }

    @Test
    void shouldPayPendingPaymentAndClearPendingTotal() {
        manager.pullTemplatesIntoMonth(EXPENSE_MONTH, List.of(RENT));
        Long pendingId = manager.getPendingPayments(EXPENSE_MONTH).getFirst().getId();

        manager.payPendingPayment(pendingId, END_DATE, BigDecimal.valueOf(850));

        assertThat(manager.getPendingPayments(EXPENSE_MONTH)).isEmpty();
        assertThat(manager.getTotalPendingPayments(EXPENSE_MONTH)).isZero();
        assertThat(manager.getFixedBudget(EXPENSE_MONTH)).isEqualByComparingTo(BigDecimal.valueOf(900));
        assertThat(manager.getExpense(EXPENSE_MONTH).getPayments().get(END_DATE))
                .anyMatch(transaction -> ((Payment) transaction).description().equals("Rent")
                        && ((Payment) transaction).amount().compareTo(BigDecimal.valueOf(850)) == 0);
    }

    @Test
    void shouldCalculateTotalPendingPaymentsAfterPayAndSkip() {
        manager.pullTemplatesIntoMonth(EXPENSE_MONTH, List.of(RENT, ETF));
        assertThat(manager.getTotalPendingPayments(EXPENSE_MONTH)).isEqualByComparingTo(BigDecimal.valueOf(1100));

        Long rentId = manager.getPendingPayments(EXPENSE_MONTH).stream()
                .filter(pending -> pending.getName().equals("Rent"))
                .findFirst().orElseThrow().getId();
        manager.removePendingPayment(rentId);
        assertThat(manager.getTotalPendingPayments(EXPENSE_MONTH)).isEqualByComparingTo(BigDecimal.valueOf(200));

        Long etfId = manager.getPendingPayments(EXPENSE_MONTH).getFirst().getId();
        manager.payPendingPayment(etfId, END_DATE, BigDecimal.valueOf(200));
        assertThat(manager.getTotalPendingPayments(EXPENSE_MONTH)).isZero();
    }

    @Test
    void shouldAdjustFixedBudgetAndReadItBack() {
        manager.adjustBudget(EXPENSE_MONTH, FIXED, BigDecimal.valueOf(123.45));

        assertThat(manager.getFixedBudget(EXPENSE_MONTH)).isEqualByComparingTo(BigDecimal.valueOf(123.45));
    }

    @Test
    void shouldAdjustLeisureBudgetAndReadItBack() {
        manager.adjustBudget(EXPENSE_MONTH, LEISURE, BigDecimal.valueOf(123.45));

        assertThat(manager.getLeisureBudget(EXPENSE_MONTH)).isEqualByComparingTo(BigDecimal.valueOf(123.45));
    }

    @Test
    void shouldAdjustSavingBudgetAndReadItBack() {
        manager.adjustBudget(EXPENSE_MONTH, SAVING, BigDecimal.valueOf(123.45));

        assertThat(manager.getSavingBudget(EXPENSE_MONTH)).isEqualByComparingTo(BigDecimal.valueOf(123.45));
    }

}
