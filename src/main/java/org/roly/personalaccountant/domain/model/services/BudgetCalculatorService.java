package org.roly.personalaccountant.domain.model.services;

import static org.roly.personalaccountant.domain.model.services.ExpenseManagerHelper.requireOpen;
import static org.roly.personalaccountant.domain.model.services.ExpenseManagerHelper.toDto;

import java.math.BigDecimal;
import java.time.YearMonth;
import org.roly.personalaccountant.domain.model.dto.OverallSumsTracker;
import org.roly.personalaccountant.domain.model.dto.Payment.PaymentType;
import org.roly.personalaccountant.domain.model.entity.MonthlyExpenseEntity;
import org.roly.personalaccountant.domain.repository.MonthlyExpenseRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class BudgetCalculatorService {

    private static final String EXPENSE_NOT_FOUND = "Expense not found: ";

    private final MonthlyExpenseRepository repository;
    private final ExpenseManagerHelper helper;

    @Autowired
    BudgetCalculatorService(MonthlyExpenseRepository repository, ExpenseManagerHelper helper) {
        this.repository = repository;
        this.helper = helper;
    }

    @Transactional(readOnly = true)
    public BigDecimal getFixedBudget(YearMonth yearMonth) {
        return repository.findByYearAndMonth(yearMonth.getYear(), yearMonth.getMonthValue())
                .map(MonthlyExpenseEntity::getFixedBudget)
                .orElse(BigDecimal.ZERO);
    }

    @Transactional(readOnly = true)
    public BigDecimal getSavingBudget(YearMonth yearMonth) {
        return repository.findByYearAndMonth(yearMonth.getYear(), yearMonth.getMonthValue())
                .map(MonthlyExpenseEntity::getSavingBudget)
                .orElse(BigDecimal.ZERO);
    }

    @Transactional(readOnly = true)
    public BigDecimal getLeisureBudget(YearMonth yearMonth) {
        return repository.findByYearAndMonth(yearMonth.getYear(), yearMonth.getMonthValue())
                .map(MonthlyExpenseEntity::getLeisureBudget)
                .orElse(BigDecimal.ZERO);
    }

    @Transactional
    public void adjustBudget(YearMonth yearMonth, PaymentType paymentType, BigDecimal newValue) {
        MonthlyExpenseEntity entity = helper.getEntity(yearMonth)
                .orElseThrow(() -> new IllegalArgumentException(EXPENSE_NOT_FOUND + yearMonth));
        requireOpen(entity);
        entity.adjustBudget(paymentType, newValue);
        repository.save(entity);
    }

    @Transactional(readOnly = true)
    public BigDecimal getProjectedSpending(YearMonth yearMonth) {
        return repository.findByYearAndMonth(yearMonth.getYear(), yearMonth.getMonthValue())
                .map(entity -> projectedSpending(entity, toDto(entity).getStatistics()))
                .orElse(BigDecimal.ZERO);
    }

    /**
     * Each budget counts as the larger of planned and spent, so overspending lowers the projection; the daily part is the allocation minus the Total
     * daily difference, so done days count their actual spend and the projection converges to the actual cash left as the month fills in.
     */
    static BigDecimal projectedSpending(MonthlyExpenseEntity entity, OverallSumsTracker stats) {
        return entity.getFixedBudget().max(stats.getFixedExpenseTotal())
                .add(entity.getLeisureBudget().max(stats.getLeisureExpenseTotal()))
                .add(entity.getSavingBudget().max(stats.getSavingExpenseTotal()))
                .add(stats.getTotalDailyAllocation())
                .subtract(stats.getTotalDailyDiff());
    }
}
