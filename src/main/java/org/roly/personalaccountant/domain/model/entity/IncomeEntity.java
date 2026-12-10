package org.roly.personalaccountant.domain.model.entity;

import static org.roly.personalaccountant.utils.Utils.normalizeMoney;

import jakarta.persistence.CheckConstraint;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Objects;

@Entity
public class IncomeEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String source;
    private LocalDate date;

    @Column(
            name = "income_value",
            precision = 19,
            scale = 2,
            nullable = false,
            check = @CheckConstraint(
                    name = "chk_income_value_non_negative",
                    constraint = "income_value >= 0"
            )
    )
    private BigDecimal value;

    @ManyToOne
    private MonthlyExpenseEntity monthlyExpense;

    protected IncomeEntity() {
    }

    public IncomeEntity(String source, LocalDate date, BigDecimal value) {
        this.source = source;
        this.date = date;
        this.value = normalizeMoney(value);
    }

    public Long getId() {
        return id;
    }

    public String getSource() {
        return source;
    }

    public void setSource(String source) {
        this.source = source;
    }

    public LocalDate getDate() {
        return date;
    }

    public void setDate(LocalDate date) {
        this.date = date;
    }

    public BigDecimal getValue() {
        return value;
    }

    public void setValue(BigDecimal value) {
        this.value = normalizeMoney(value);
    }

    public MonthlyExpenseEntity getMonthlyExpense() {
        return monthlyExpense;
    }

    public void setMonthlyExpense(MonthlyExpenseEntity monthlyExpense) {
        this.monthlyExpense = monthlyExpense;
    }

    @Override
    public boolean equals(Object o) {
        if (o == null || getClass() != o.getClass()) {
            return false;
        }

        IncomeEntity that = (IncomeEntity) o;
        return value.compareTo(that.value) == 0 && Objects.equals(source, that.source) && Objects.equals(date,
                that.date);
    }

    @Override
    public int hashCode() {
        int result = Objects.hashCode(source);
        result = 31 * result + Objects.hashCode(date);
        result = 31 * result + value.stripTrailingZeros().hashCode();
        return result;
    }
}
