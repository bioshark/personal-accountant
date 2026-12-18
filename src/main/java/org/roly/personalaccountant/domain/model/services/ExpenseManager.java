package org.roly.personalaccountant.domain.model.services;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.Optional;
import org.roly.personalaccountant.domain.model.dto.Income;
import org.roly.personalaccountant.domain.model.dto.MonthDetail;
import org.roly.personalaccountant.domain.model.dto.MonthSummary;
import org.roly.personalaccountant.domain.model.dto.MonthlyExpenses;
import org.roly.personalaccountant.domain.model.dto.Payment;
import org.roly.personalaccountant.domain.model.dto.Payment.PaymentType;
import org.roly.personalaccountant.domain.model.entity.MonthlyExpenseEntity;
import org.roly.personalaccountant.domain.model.entity.PendingPaymentEntity;
import org.roly.personalaccountant.domain.model.entity.RecurringPaymentTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Service
public class ExpenseManager {

    private final PaymentService paymentService;
    private final IncomeService incomeService;
    private final MonthlyExpenseService monthlyExpenseService;
    private final BudgetCalculatorService budgetCalculatorService;
    private final SavingsService savingsService;
    private final PendingPaymentService pendingPaymentService;

    @Autowired
    public ExpenseManager(PaymentService paymentService, IncomeService incomeService, MonthlyExpenseService monthlyExpenseService,
            BudgetCalculatorService budgetCalculatorService, SavingsService savingsService, PendingPaymentService pendingPaymentService) {
        this.paymentService = paymentService;
        this.incomeService = incomeService;
        this.monthlyExpenseService = monthlyExpenseService;
        this.budgetCalculatorService = budgetCalculatorService;
        this.savingsService = savingsService;
        this.pendingPaymentService = pendingPaymentService;
    }

    public void addNewMonthlyExpense(String expenseName, LocalDate startDate, LocalDate endDate, List<RecurringPaymentTemplate> templates) {
        monthlyExpenseService.addNewMonthlyExpense(expenseName, startDate, endDate, templates);
    }

    public void editMonth(YearMonth yearMonth, String newName, LocalDate newStartDate, LocalDate newEndDate) {
        monthlyExpenseService.editMonth(yearMonth, newName, newStartDate, newEndDate);
    }

    public boolean deleteMonthlyExpense(YearMonth yearMonth) {
        return monthlyExpenseService.deleteMonthlyExpense(yearMonth);
    }

    public MonthlyExpenses getExpense(YearMonth yearMonth) {
        return monthlyExpenseService.getExpense(yearMonth);
    }

    public Optional<MonthDetail> getMonthDetail(YearMonth yearMonth) {
        return monthlyExpenseService.getMonthDetail(yearMonth);
    }

    public MonthlyExpenseEntity toggleDayDone(LocalDate date) {
        return monthlyExpenseService.toggleDayDone(date);
    }

    public MonthlyExpenseEntity toggleMonthDone(YearMonth yearMonth) {
        return monthlyExpenseService.toggleMonthDone(yearMonth);
    }

    public List<MonthSummary> getMonthSummaries() {
        return monthlyExpenseService.getMonthSummaries();
    }

    public void clearExpenses() {
        monthlyExpenseService.clearExpenses();
    }

    public MonthlyExpenseEntity addPayment(Payment payment) {
        return paymentService.addPayment(payment);
    }

    public MonthlyExpenseEntity removePayment(Payment payment) {
        return paymentService.removePayment(payment);
    }

    public MonthlyExpenseEntity removePaymentById(Long paymentId) {
        return paymentService.removePaymentById(paymentId);
    }

    public MonthlyExpenseEntity editPayment(Long paymentId, String description, LocalDate date, BigDecimal amount, PaymentType type,
            String category) {
        return paymentService.editPayment(paymentId, description, date, amount, type, category);
    }

    public MonthlyExpenseEntity addIncome(Income income) {
        return incomeService.addIncome(income);
    }

    public MonthlyExpenseEntity removeIncome(Income income) {
        return incomeService.removeIncome(income);
    }

    public MonthlyExpenseEntity removeIncomeById(Long incomeId) {
        return incomeService.removeIncomeById(incomeId);
    }

    public MonthlyExpenseEntity editIncome(Long incomeId, String source, LocalDate date, BigDecimal value) {
        return incomeService.editIncome(incomeId, source, date, value);
    }

    public BigDecimal getFixedBudget(YearMonth yearMonth) {
        return budgetCalculatorService.getFixedBudget(yearMonth);
    }

    public BigDecimal getSavingBudget(YearMonth yearMonth) {
        return budgetCalculatorService.getSavingBudget(yearMonth);
    }

    public BigDecimal getLeisureBudget(YearMonth yearMonth) {
        return budgetCalculatorService.getLeisureBudget(yearMonth);
    }

    public void adjustBudget(YearMonth yearMonth, PaymentType paymentType, BigDecimal newValue) {
        budgetCalculatorService.adjustBudget(yearMonth, paymentType, newValue);
    }

    public BigDecimal getProjectedSpending(YearMonth yearMonth) {
        return budgetCalculatorService.getProjectedSpending(yearMonth);
    }

    public MonthlyExpenseEntity addSaving(YearMonth yearMonth, String name, double percentage) {
        return savingsService.addSaving(yearMonth, name, percentage);
    }

    public MonthlyExpenseEntity removeSavingById(Long savingId) {
        return savingsService.removeSavingById(savingId);
    }

    public MonthlyExpenseEntity editSaving(Long savingId, String name, double percentage) {
        return savingsService.editSaving(savingId, name, percentage);
    }

    public MonthlyExpenseEntity pullTemplatesIntoMonth(YearMonth yearMonth, List<RecurringPaymentTemplate> templates) {
        return pendingPaymentService.pullTemplatesIntoMonth(yearMonth, templates);
    }

    public MonthlyExpenseEntity payPendingPayment(Long pendingId, LocalDate date, BigDecimal amount) {
        return pendingPaymentService.payPendingPayment(pendingId, date, amount);
    }

    public MonthlyExpenseEntity removePendingPayment(Long pendingId) {
        return pendingPaymentService.removePendingPayment(pendingId);
    }

    public BigDecimal getTotalPendingPayments(YearMonth yearMonth) {
        return pendingPaymentService.getTotalPendingPayments(yearMonth);
    }

    public List<PendingPaymentEntity> getPendingPayments(YearMonth yearMonth) {
        return pendingPaymentService.getPendingPayments(yearMonth);
    }

}
