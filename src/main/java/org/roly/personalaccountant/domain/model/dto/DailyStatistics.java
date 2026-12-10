package org.roly.personalaccountant.domain.model.dto;

import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.Objects;

public class DailyStatistics {

    private static final BigDecimal DEFAULT_MAX_ALLOCATION = BigDecimal.TEN;
    private static final BigDecimal SATURDAY_MAX_ALLOCATION = BigDecimal.valueOf(100);
    private final LocalDate date;
    private final BigDecimal dailyMaxAllocation;

    private BigDecimal dailyTotalExpenditure = BigDecimal.ZERO;
    private boolean isDayDone = false;

    public DailyStatistics(LocalDate date) {
        this.date = date;
        this.dailyMaxAllocation = allocationFor(date);
    }

    public static BigDecimal allocationFor(LocalDate date) {
        return date.getDayOfWeek().equals(DayOfWeek.SATURDAY) ? SATURDAY_MAX_ALLOCATION : DEFAULT_MAX_ALLOCATION;
    }

    public static BigDecimal totalAllocation(LocalDate startInclusive, LocalDate endInclusive) {
        BigDecimal total = BigDecimal.ZERO;
        for (LocalDate day = startInclusive; !day.isAfter(endInclusive); day = day.plusDays(1)) {
            total = total.add(allocationFor(day));
        }
        return total;
    }

    public LocalDate getDate() {
        return date;
    }

    public BigDecimal getDailyMaxAllocation() {
        return dailyMaxAllocation;
    }

    public BigDecimal getDailyTotalExpenditure() {
        return dailyTotalExpenditure;
    }

    public void addDailyExpenditure(BigDecimal dailyTotalExpenditure) {
        this.dailyTotalExpenditure = this.dailyTotalExpenditure.add(dailyTotalExpenditure);
    }

    public boolean isSaturday() {
        return this.date.getDayOfWeek().equals(DayOfWeek.SATURDAY);
    }

    public boolean isWeekEnd() {
        return this.date.getDayOfWeek().equals(DayOfWeek.SATURDAY) || this.date.getDayOfWeek().equals(DayOfWeek.SUNDAY);
    }

    public BigDecimal getDailyDifference() {
        if (isDayDone()) {
            return getDailyMaxAllocation().subtract(getDailyTotalExpenditure());
        }
        return BigDecimal.ZERO;
    }

    public boolean isDayDone() {
        return isDayDone;
    }

    public void setDayDone(boolean dayDone) {
        isDayDone = dayDone;
    }

    @Override
    public boolean equals(Object o) {
        if (o == null || getClass() != o.getClass()) {
            return false;
        }

        DailyStatistics that = (DailyStatistics) o;
        return dailyMaxAllocation.compareTo(that.dailyMaxAllocation) == 0
                && dailyTotalExpenditure.compareTo(that.dailyTotalExpenditure) == 0
                && Objects.equals(date, that.date);
    }

    @Override
    public int hashCode() {
        return Objects.hash(date, dailyMaxAllocation.stripTrailingZeros(), dailyTotalExpenditure.stripTrailingZeros());
    }
}
