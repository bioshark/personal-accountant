package org.roly.personalaccountant.domain.model.dto;

import static org.roly.personalaccountant.utils.StructuredLoggerHelper.ACTION_1_PARAMS;
import static org.roly.personalaccountant.utils.StructuredLoggerHelper.action;
import static org.roly.personalaccountant.utils.StructuredLoggerHelper.key;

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
    private double cashTotal;
    private double cashLeft;
    private double fixedExpenseTotal;
    private double dailyExpenseTotal;
    private double leisureExpenseTotal;
    private double savingExpenseTotal;

    public OverallSumsTracker(Set<LocalDate> days) {
        days.forEach(day -> dailyPayments.put(day, new DailyStatistics(day)));
        savings.add(this.defaultSaving);
    }

    @Override
    public void onAdd(BaseTransaction transaction) {
        var cashLeftTemp = cashLeft;
        var cashTotalTemp = cashTotal;

        try {
            switch (transaction) {
                case Payment payment -> {
                    cashLeft -= payment.amount();
                    switch (payment.type()) {
                        case FIXED -> fixedExpenseTotal += payment.amount();
                        case DAILY -> {
                            dailyPayments.get(payment.date()).addDailyExpenditure(payment.amount());
                            dailyExpenseTotal += payment.amount();
                        }
                        case LEISURE -> leisureExpenseTotal += payment.amount();
                        case SAVING -> savingExpenseTotal += payment.amount();
                    }
                }
                case Income income -> {
                    cashTotal += income.value();
                    cashLeft += income.value();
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
        if (cashTotal > 0) {
            corePercentage = getCoreTotal() / cashTotal * 100;
            wantPercentage = getWantTotal() / cashTotal * 100;
            savePercentage = getSaveTotal() / cashTotal * 100;
        }
        percentages.setCorePercentage(corePercentage);
        percentages.setWantPercentage(wantPercentage);
        percentages.setSavePercentage(savePercentage);
    }

    public double getCoreTotal() {
        return dailyExpenseTotal + fixedExpenseTotal;
    }

    public double getWantTotal() {
        return getLeisureExpenseTotal();
    }

    public double getSaveTotal() {
        return savingExpenseTotal + cashLeft;
    }

    private void adjustSavings(double cashLeft) {
        for (Saving saving : savings) {
            saving.calculateValue(cashLeft);
        }
    }

    public double getCashTotal() {
        return cashTotal;
    }

    public double getCashLeft() {
        return cashLeft;
    }

    public double getFixedExpenseTotal() {
        return fixedExpenseTotal;
    }

    public double getDailyExpenseTotal() {
        return dailyExpenseTotal;
    }

    public double getLeisureExpenseTotal() {
        return leisureExpenseTotal;
    }

    public double getSavingExpenseTotal() {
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
        if (percentage > unallocatedPercentage) {
            throw new IllegalArgumentException("Saving percentage is higher than unallocated percentage");
        }
        double allPercentagesWithoutTheChangedOne = this.savings.stream()
                .filter(s -> !s.equals(this.defaultSaving))
                .filter(s ->  s.getId() != savingId)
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

    public double getTotalDailyAllocation() {
        return dailyPayments.values().stream()
                .mapToDouble(DailyStatistics::getDailyMaxAllocation)
                .sum();
    }

    public double getTotalDailyDiff() {
        return dailyPayments.values().stream()
                .mapToDouble(DailyStatistics::getDailyDifference)
                .sum();
    }

    private Saving getSaving(long savingId) {
        return this.savings.stream()
                .filter(s -> !s.equals(this.defaultSaving))
                .filter(s -> s.getId() == savingId)
                .findFirst()
                .orElse(null);

    }
}
