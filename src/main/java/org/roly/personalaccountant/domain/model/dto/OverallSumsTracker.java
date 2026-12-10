package org.roly.personalaccountant.domain.model.dto;

import static org.roly.personalaccountant.utils.StructuredLoggerHelper.ACTION_1_PARAMS;
import static org.roly.personalaccountant.utils.StructuredLoggerHelper.action;
import static org.roly.personalaccountant.utils.StructuredLoggerHelper.key;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.roly.personalaccountant.domain.notifiers.Listener;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class OverallSumsTracker implements Listener<BaseTransaction> {

    private static final Logger LOGGER = LoggerFactory.getLogger(OverallSumsTracker.class);
    private static final long MAX_PERCENTAGE = 100L;

    private final Map<LocalDate, DailyStatistics> dailyPayments = new HashMap<>();
    private final List<Saving> savings = new ArrayList<>();
    private double unallocatedPercentage = MAX_PERCENTAGE;
    private final Saving defaultSaving = new Saving(null, "Unallocated", unallocatedPercentage);
    private final Percentages percentages = new Percentages();
    private BigDecimal cashTotal = BigDecimal.ZERO;
    private BigDecimal cashLeft = BigDecimal.ZERO;
    private BigDecimal fixedExpenseTotal = BigDecimal.ZERO;
    private BigDecimal dailyExpenseTotal = BigDecimal.ZERO;
    private BigDecimal leisureExpenseTotal = BigDecimal.ZERO;
    private BigDecimal savingExpenseTotal = BigDecimal.ZERO;

    public OverallSumsTracker(Set<LocalDate> days) {
        days.forEach(day -> dailyPayments.put(day, new DailyStatistics(day)));
        savings.add(this.defaultSaving);
    }

    @Override
    public void onAdd(BaseTransaction transaction) {
        BigDecimal cashLeftTemp = cashLeft;
        BigDecimal cashTotalTemp = cashTotal;

        try {
            switch (transaction) {
                case Payment payment -> {
                    cashLeft = cashLeft.subtract(payment.amount());
                    switch (payment.type()) {
                        case FIXED -> fixedExpenseTotal = fixedExpenseTotal.add(payment.amount());
                        case DAILY -> {
                            dailyPayments.get(payment.date()).addDailyExpenditure(payment.amount());
                            dailyExpenseTotal = dailyExpenseTotal.add(payment.amount());
                        }
                        case LEISURE -> leisureExpenseTotal = leisureExpenseTotal.add(payment.amount());
                        case SAVING -> savingExpenseTotal = savingExpenseTotal.add(payment.amount());
                    }
                }
                case Income income -> {
                    cashTotal = cashTotal.add(income.value());
                    cashLeft = cashLeft.add(income.value());
                }
                default -> LOGGER.error(ACTION_1_PARAMS, action("Transaction is of wrong type"), key(transaction));
            }
        } catch (Exception e) {
            cashLeft = cashLeftTemp;
            cashTotal = cashTotalTemp;
            throw e;
        }
        adjustSavings(cashLeft);
        adjustPercentages();
    }

    private void adjustPercentages() {
        double corePercentage = 0.0;
        double wantPercentage = 0.0;
        double savePercentage = 0.0;
        if (cashTotal.signum() > 0) {
            double total = cashTotal.doubleValue();
            corePercentage = getCoreTotal().doubleValue() / total * 100;
            wantPercentage = getWantTotal().doubleValue() / total * 100;
            savePercentage = getSaveTotal().doubleValue() / total * 100;
        }
        percentages.setCorePercentage(corePercentage);
        percentages.setWantPercentage(wantPercentage);
        percentages.setSavePercentage(savePercentage);
    }

    public BigDecimal getCoreTotal() {
        return dailyExpenseTotal.add(fixedExpenseTotal);
    }

    public BigDecimal getWantTotal() {
        return getLeisureExpenseTotal();
    }

    public BigDecimal getSaveTotal() {
        return savingExpenseTotal.add(cashLeft);
    }

    private void adjustSavings(BigDecimal cashLeft) {
        for (Saving saving : savings) {
            saving.calculateValue(cashLeft);
        }
    }

    public BigDecimal getCashTotal() {
        return cashTotal;
    }

    public BigDecimal getCashLeft() {
        return cashLeft;
    }

    public BigDecimal getFixedExpenseTotal() {
        return fixedExpenseTotal;
    }

    public BigDecimal getDailyExpenseTotal() {
        return dailyExpenseTotal;
    }

    public BigDecimal getLeisureExpenseTotal() {
        return leisureExpenseTotal;
    }

    public BigDecimal getSavingExpenseTotal() {
        return savingExpenseTotal;
    }

    public Map<LocalDate, DailyStatistics> getDailyPayments() {
        return Map.copyOf(dailyPayments);
    }

    public List<Saving> getSavings() {
        return List.copyOf(savings);
    }

    public void addSaving(Saving saving) {
        if (saving.getPercentage() > unallocatedPercentage) {
            throw new IllegalArgumentException("Saving percentage is higher than unallocated percentage");
        }
        this.savings.add(saving);
        adjustUnallocated();
        adjustSavings(cashLeft);
    }

    public void editSavings(long savingId, String newName, double percentage) {
        if (percentage > MAX_PERCENTAGE) {
            throw new IllegalArgumentException("Saving percentage is higher than unallocated percentage");
        }
        double allPercentagesWithoutTheChangedOne = this.savings.stream()
                .filter(s -> !s.equals(this.defaultSaving))
                .filter(s -> s.getId() != savingId)
                .mapToDouble(Saving::getPercentage)
                .sum();
        if (allPercentagesWithoutTheChangedOne + percentage > MAX_PERCENTAGE) {
            throw new IllegalArgumentException("Saving percentage is higher than 100%");
        }
        Saving newSaving = getSaving(savingId);
        newSaving.setName(newName);
        newSaving.setPercentage(percentage);
        adjustUnallocated();
        adjustSavings(cashLeft);
    }

    public void removeSaving(Saving saving) {
        this.savings.remove(saving);
        adjustUnallocated();
        adjustSavings(cashLeft);
    }

    private void adjustUnallocated() {
        double allPercentages = this.savings.stream()
                .filter(s -> !s.equals(this.defaultSaving))
                .mapToDouble(Saving::getPercentage)
                .sum();
        this.unallocatedPercentage = 100 - allPercentages;
        this.defaultSaving.setPercentage(unallocatedPercentage);
    }

    public Percentages getPercentages() {
        return percentages;
    }

    public BigDecimal getTotalDailyAllocation() {
        return dailyPayments.values().stream()
                .map(DailyStatistics::getDailyMaxAllocation)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public BigDecimal getTotalDailyDiff() {
        return dailyPayments.values().stream()
                .map(DailyStatistics::getDailyDifference)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private Saving getSaving(long savingId) {
        return this.savings.stream()
                .filter(s -> !s.equals(this.defaultSaving))
                .filter(s -> s.getId() == savingId)
                .findFirst()
                .orElse(null);
    }
}
