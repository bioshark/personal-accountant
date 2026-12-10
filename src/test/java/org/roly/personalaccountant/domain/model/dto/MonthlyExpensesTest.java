package org.roly.personalaccountant.domain.model.dto;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.roly.personalaccountant.domain.model.dto.Payment.PaymentType.FIXED;
import static org.roly.personalaccountant.domain.model.dto.Payment.PaymentType.LEISURE;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import org.junit.jupiter.api.Test;

class MonthlyExpensesTest {

    private static final LocalDate START_DATE = LocalDate.of(2025, 5, 27);
    private static final LocalDate END_DATE = LocalDate.of(2025, 6, 26);

    @Test
    void shouldUseDefaultNameWhenNoneIsGiven() {
        assertThat(new MonthlyExpenses(null, START_DATE, END_DATE).getExpenseName()).isEqualTo("June 2025");
    }

    @Test
    void shouldKeepCustomName() {
        assertThat(new MonthlyExpenses("Summer", START_DATE, END_DATE).getExpenseName()).isEqualTo("Summer");
    }

    @Test
    void shouldRejectNameLongerThan255Characters() {
        String name = "a".repeat(256);

        assertThatThrownBy(() -> new MonthlyExpenses(name, START_DATE, END_DATE)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void shouldAcceptNameOf255Characters() {
        String name = "a".repeat(255);

        assertThat(new MonthlyExpenses(name, START_DATE, END_DATE).getExpenseName()).isEqualTo(name);
    }

    @Test
    void shouldUseDefaultNameWhenBlankNameIsGiven() {
        assertThat(new MonthlyExpenses("", START_DATE, END_DATE).getExpenseName()).isEqualTo("June 2025");
        assertThat(new MonthlyExpenses("   ", START_DATE, END_DATE).getExpenseName()).isEqualTo("June 2025");
    }

    @Test
    void shouldRejectPaymentOutsideMonthWithClearError() {
        MonthlyExpenses month = new MonthlyExpenses(null, START_DATE, END_DATE);
        Payment outside = new Payment(null, "food", "food", FIXED, BigDecimal.valueOf(10), END_DATE.plusDays(1));

        assertThatThrownBy(() -> month.addPayment(outside))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining(END_DATE.plusDays(1).toString());
        assertThat(month.getStatistics().getFixedExpenseTotal()).isZero();
    }

    @Test
    void shouldComputeYearMonthAndReturnInclusiveEndDate() {
        MonthlyExpenses month = new MonthlyExpenses(null, START_DATE, END_DATE);

        assertThat(month.getYearMonth()).isEqualTo(YearMonth.of(2025, 6));
        assertThat(month.getEndDate()).isEqualTo(END_DATE);
    }

    @Test
    void shouldGroupPaymentsByCategoryForType() {
        MonthlyExpenses month = new MonthlyExpenses(null, START_DATE, END_DATE);
        Payment foodOne = new Payment(null, "Lunch", "Food", FIXED, BigDecimal.valueOf(10), START_DATE);
        Payment foodTwo = new Payment(null, "Dinner", "Food", FIXED, BigDecimal.valueOf(15), END_DATE);
        Payment media = new Payment(null, "Movie", "Media", FIXED, BigDecimal.valueOf(7), START_DATE);
        Payment leisureFood = new Payment(null, "Game", "Food", LEISURE, BigDecimal.valueOf(20), END_DATE);
        month.addPayment(foodOne);
        month.addPayment(foodTwo);
        month.addPayment(media);
        month.addPayment(leisureFood);

        assertThat(month.getPaymentsTypePerCategory(FIXED)).containsOnlyKeys("Food", "Media");
        assertThat(month.getPaymentsTypePerCategory(FIXED).get("Food")).containsExactly(foodOne, foodTwo);
        assertThat(month.getPaymentsTypePerCategory(FIXED).get("Media")).containsExactly(media);
    }

    @Test
    void shouldSumPaymentsByCategoryForType() {
        MonthlyExpenses month = new MonthlyExpenses(null, START_DATE, END_DATE);
        month.addPayment(new Payment(null, "Lunch", "Food", FIXED, BigDecimal.valueOf(10), START_DATE));
        month.addPayment(new Payment(null, "Dinner", "Food", FIXED, BigDecimal.valueOf(15), END_DATE));
        month.addPayment(new Payment(null, "Movie", "Media", FIXED, BigDecimal.valueOf(7), START_DATE));

        assertThat(month.getSumsTypePerCategory(FIXED).get("Food")).isEqualByComparingTo("25.00");
        assertThat(month.getSumsTypePerCategory(FIXED).get("Media")).isEqualByComparingTo("7.00");
    }

}
