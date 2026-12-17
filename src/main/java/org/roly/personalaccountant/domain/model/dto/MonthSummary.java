package org.roly.personalaccountant.domain.model.dto;

import static org.roly.personalaccountant.utils.Utils.initCap;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import org.roly.personalaccountant.utils.PaymentsGenerator;

public record MonthSummary(YearMonth yearMonth, String expenseName, LocalDate startDate, LocalDate endDate, boolean done, BigDecimal cashTotal,
                           BigDecimal fixedExpenseTotal, BigDecimal cashLeft) {

    /**
     * Constructor for {@code MonthlyExpenseRepository.findMonthSummaries}. The sums arrive as {@code null} for a month without incomes or payments,
     * and the name and end date fall back the same way {@link MonthlyExpenses} does for legacy rows.
     */
    public MonthSummary(int year, int month, String expenseName, LocalDate startDate, LocalDate endDate, boolean done, BigDecimal incomeTotal,
            BigDecimal fixedTotal, BigDecimal paymentTotal) {
        this(YearMonth.of(year, month), nameOrDefault(expenseName, YearMonth.of(year, month)), startDate,
                PaymentsGenerator.resolveEndDate(startDate, endDate), done, orZero(incomeTotal), orZero(fixedTotal),
                orZero(incomeTotal).subtract(orZero(paymentTotal)));
    }

    private static String nameOrDefault(String expenseName, YearMonth yearMonth) {
        return expenseName == null || expenseName.isBlank() ? initCap(yearMonth.getMonth().toString()) + " " + yearMonth.getYear() : expenseName;
    }

    private static BigDecimal orZero(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }
}
