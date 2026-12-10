package org.roly.personalaccountant.domain.model.dto;

import static org.roly.personalaccountant.utils.Utils.initCap;
import static org.roly.personalaccountant.utils.Utils.map;
import static org.roly.personalaccountant.utils.Utils.validateStringFieldsOnLength;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.SequencedMap;
import java.util.Set;
import java.util.stream.Collectors;
import org.roly.personalaccountant.domain.model.dto.Payment.PaymentType;
import org.roly.personalaccountant.domain.notifiers.ReactiveList;
import org.roly.personalaccountant.utils.PaymentsGenerator;

public class MonthlyExpenses {

    private final LinkedHashMap<LocalDate, ReactiveList<BaseTransaction>> payments;
    private final LocalDate startDate;
    private final ReactiveList<BaseTransaction> incomes;
    private final YearMonth yearMonth;
    private final OverallSumsTracker statistics;
    private final String expenseName;
    private boolean done;

    public MonthlyExpenses(String expenseName, LocalDate startDate, LocalDate endDate) {
        if (endDate != null && startDate.isAfter(endDate)) {
            throw new IllegalArgumentException("Start date can't be after end date");
        }
        validateStringFieldsOnLength(map("expenseName", expenseName));
        String normalizedExpenseName = expenseName == null || expenseName.isBlank() ? null : expenseName;
        this.startDate = startDate;
        this.incomes = new ReactiveList<>();
        this.payments = PaymentsGenerator.initializeEmptyMonth(startDate, endDate);
        this.yearMonth = computeMonth(this.payments.keySet());
        this.expenseName = normalizedExpenseName == null ?
                initCap(yearMonth.getMonth().toString()) + " " + yearMonth.getYear() :
                normalizedExpenseName;
        this.statistics = new OverallSumsTracker(payments.keySet());
        registrations();
    }

    private YearMonth computeMonth(Set<LocalDate> localDates) {
        if (!localDates.isEmpty()) {
            return YearMonth.from(localDates.stream().skip(localDates.size() / 2).findFirst().orElseThrow());
        }
        throw new IllegalArgumentException("No dates found");
    }

    private void registrations() {
        this.incomes.registerListener(statistics);
        this.payments.forEach((key, value) -> value.registerListener(statistics));
    }

    public void addIncome(Income income) {
        this.incomes.add(income);
    }

    public void addPayment(Payment payment) {
        ReactiveList<BaseTransaction> day = payments.get(payment.date());
        if (day == null) {
            throw new IllegalArgumentException("Date " + payment.date() + " is outside the month range (" + startDate + " to " + getEndDate() + ")");
        }
        day.add(payment);
    }

    public SequencedMap<LocalDate, List<BaseTransaction>> getPayments() {
        return new LinkedHashMap<>(payments);
    }

    public LocalDate getStartDate() {
        return startDate;
    }

    public LocalDate getEndDate() {
        return payments.sequencedKeySet().getLast();
    }

    public List<BaseTransaction> getIncomes() {
        return List.copyOf(incomes);
    }

    public YearMonth getYearMonth() {
        return yearMonth;
    }

    public OverallSumsTracker getStatistics() {
        return statistics;
    }

    public String getExpenseName() {
        return expenseName;
    }

    public boolean isDone() {
        return done;
    }

    public void setDone(boolean done) {
        this.done = done;
    }

    public Map<String, List<Payment>> getPaymentsTypePerCategory(PaymentType type) {
        return payments.values().stream()
                .flatMap(Collection::stream)
                .map(Payment.class::cast)
                .filter(p -> type.equals(p.type()))
                .collect(Collectors.groupingBy(Payment::category));
    }

    public Map<String, BigDecimal> getSumsTypePerCategory(PaymentType type) {
        return payments.values().stream()
                .flatMap(Collection::stream)
                .map(Payment.class::cast)
                .filter(p -> type.equals(p.type()))
                .collect(Collectors.groupingBy(Payment::category, Collectors.reducing(BigDecimal.ZERO, Payment::amount, BigDecimal::add)));
    }

    @Override
    public boolean equals(Object o) {
        if (o == null || getClass() != o.getClass()) {
            return false;
        }

        MonthlyExpenses that = (MonthlyExpenses) o;
        return Objects.equals(payments, that.payments) && Objects.equals(startDate, that.startDate) && Objects.equals(
                incomes, that.incomes) && Objects.equals(yearMonth, that.yearMonth) && Objects.equals(statistics,
                that.statistics);
    }

    @Override
    public int hashCode() {
        int result = Objects.hashCode(payments);
        result = 31 * result + Objects.hashCode(startDate);
        result = 31 * result + incomes.hashCode();
        result = 31 * result + Objects.hashCode(yearMonth);
        return result;
    }

    @Override
    public String toString() {
        return "MonthlyExpenses{" +
                "payments=" + payments +
                ", startDate=" + startDate +
                ", incomes=" + incomes +
                '}';
    }
}
