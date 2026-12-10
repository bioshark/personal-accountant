package org.roly.personalaccountant.domain.model.entity;

import static org.roly.personalaccountant.utils.Utils.normalizeMoney;

import jakarta.persistence.CascadeType;
import jakarta.persistence.CheckConstraint;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.hibernate.annotations.ColumnDefault;
import org.roly.personalaccountant.domain.model.dto.Payment.PaymentType;

@Entity
@Table(uniqueConstraints = @UniqueConstraint(columnNames = {"expense_year", "expense_month"}))
public class MonthlyExpenseEntity {

    private static final String NO_BUDGET_FOR_TYPE = "No budget for type";
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "expense_year")
    private int year;

    @Column(name = "expense_month")
    private int month;
    private LocalDate startDate;
    private LocalDate endDate;
    private String expenseName;
    @ColumnDefault("0")
    @Column(
            name = "fixed_budget",
            precision = 19,
            scale = 2,
            nullable = false,
            check = @CheckConstraint(
                    name = "chk_fixed_budget_non_negative",
                    constraint = "fixed_budget >= 0"
            )
    )
    private BigDecimal fixedBudget = BigDecimal.ZERO;
    @ColumnDefault("0")
    @Column(
            name = "leisure_budget",
            precision = 19,
            scale = 2,
            nullable = false,
            check = @CheckConstraint(
                    name = "chk_leisure_budget_non_negative",
                    constraint = "leisure_budget >= 0"
            )
    )
    private BigDecimal leisureBudget = BigDecimal.ZERO;
    @ColumnDefault("0")
    @Column(
            name = "saving_budget",
            precision = 19,
            scale = 2,
            nullable = false,
            check = @CheckConstraint(
                    name = "chk_saving_budget_non_negative",
                    constraint = "saving_budget >= 0"
            )
    )
    private BigDecimal savingBudget = BigDecimal.ZERO;
    @ColumnDefault("false")
    private boolean monthDone;

    @OneToMany(mappedBy = "monthlyExpense", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    private final List<PaymentEntity> payments = new ArrayList<>();

    @OneToMany(mappedBy = "monthlyExpense", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    private final List<IncomeEntity> incomes = new ArrayList<>();

    @ElementCollection(fetch = FetchType.EAGER)
    private final Set<LocalDate> doneDays = new HashSet<>();

    @OneToMany(mappedBy = "monthlyExpense", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    private final List<SavingEntity> savings = new ArrayList<>();

    @OneToMany(mappedBy = "monthlyExpense", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    private final List<PendingPaymentEntity> pendingPayments = new ArrayList<>();

    protected MonthlyExpenseEntity() {
    }

    public MonthlyExpenseEntity(int year, int month, LocalDate startDate, LocalDate endDate, String expenseName) {
        this.year = year;
        this.month = month;
        this.startDate = startDate;
        this.endDate = endDate;
        this.expenseName = expenseName;
    }

    public Long getId() {
        return id;
    }

    public int getYear() {
        return year;
    }

    public int getMonth() {
        return month;
    }

    public LocalDate getStartDate() {
        return startDate;
    }

    public void setStartDate(LocalDate startDate) {
        this.startDate = startDate;
    }

    public LocalDate getEndDate() {
        return endDate;
    }

    public void setEndDate(LocalDate endDate) {
        this.endDate = endDate;
    }

    public String getExpenseName() {
        return expenseName;
    }

    public void setExpenseName(String expenseName) {
        this.expenseName = expenseName;
    }

    public BigDecimal getFixedBudget() {
        return fixedBudget;
    }

    public BigDecimal getSavingBudget() {
        return savingBudget;
    }

    public BigDecimal getLeisureBudget() {
        return leisureBudget;
    }

    public void adjustBudget(PendingPaymentEntity pending) {
        switch (pending.getType()) {
            case FIXED -> fixedBudget = fixedBudget.add(pending.getAmount());
            case LEISURE -> leisureBudget = leisureBudget.add(pending.getAmount());
            case SAVING -> savingBudget = savingBudget.add(pending.getAmount());
            default -> throw new IllegalArgumentException(NO_BUDGET_FOR_TYPE);
        }
    }

    public void adjustBudget(PaymentType paymentType, BigDecimal newValue) {
        BigDecimal normalizedValue = normalizeMoney(newValue);
        switch (paymentType) {
            case FIXED -> fixedBudget = normalizedValue;
            case LEISURE -> leisureBudget = normalizedValue;
            case SAVING -> savingBudget = normalizedValue;
            default -> throw new IllegalArgumentException(NO_BUDGET_FOR_TYPE);
        }
    }

    public void removeFromBudget(PendingPaymentEntity pending) {
        switch (pending.getType()) {
            case FIXED -> fixedBudget = fixedBudget.subtract(checkBudgetRemains(pending.getAmount(), fixedBudget));
            case LEISURE -> leisureBudget = leisureBudget.subtract(checkBudgetRemains(pending.getAmount(), leisureBudget));
            case SAVING -> savingBudget = savingBudget.subtract(checkBudgetRemains(pending.getAmount(), savingBudget));
            default -> throw new IllegalArgumentException(NO_BUDGET_FOR_TYPE);
        }
    }

    private BigDecimal checkBudgetRemains(BigDecimal amount, BigDecimal budget) {
        BigDecimal remaining = budget.subtract(amount);
        if (remaining.signum() < 0) {
            throw new IllegalArgumentException("Can't skip payment, remaining budget: " + remaining + " is negative!");
        }
        return amount;
    }

    public List<PaymentEntity> getPayments() {
        return payments;
    }

    public List<IncomeEntity> getIncomes() {
        return incomes;
    }

    public void addPayment(PaymentEntity payment) {
        payments.add(payment);
        payment.setMonthlyExpense(this);
    }

    public void addIncome(IncomeEntity income) {
        incomes.add(income);
        income.setMonthlyExpense(this);
    }

    public void removeIncome(IncomeEntity income) {
        incomes.remove(income);
    }

    public void removePayment(PaymentEntity payment) {
        payments.remove(payment);
    }

    public Set<LocalDate> getDoneDays() {
        return doneDays;
    }

    public List<SavingEntity> getSavings() {
        return savings;
    }

    public void addSaving(SavingEntity saving) {
        savings.add(saving);
        saving.setMonthlyExpense(this);
    }

    public List<PendingPaymentEntity> getPendingPayments() {
        return pendingPayments;
    }

    public void addPendingPayment(PendingPaymentEntity pendingPayment) {
        pendingPayments.add(pendingPayment);
        pendingPayment.setMonthlyExpense(this);
    }

    public void toggleDayDone(LocalDate date) {
        if (!doneDays.remove(date)) {
            doneDays.add(date);
        }
    }

    public boolean isMonthDone() {
        return monthDone;
    }

    public void toggleMonthDone() {
        monthDone = !monthDone;
    }
}
