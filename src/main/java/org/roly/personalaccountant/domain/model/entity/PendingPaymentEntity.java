package org.roly.personalaccountant.domain.model.entity;

import static org.roly.personalaccountant.utils.Utils.normalizeMoney;

import jakarta.persistence.CheckConstraint;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;
import java.math.BigDecimal;
import org.roly.personalaccountant.domain.model.dto.Payment.PaymentType;

@Entity
public class PendingPaymentEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String name;

    @Column(
            name = "amount",
            precision = 19,
            scale = 2,
            nullable = false,
            check = @CheckConstraint(
                    name = "chk_pending_amount_non_negative",
                    constraint = "amount >= 0"
            )
    )
    private BigDecimal amount;

    private String category;

    @Enumerated(EnumType.STRING)
    private PaymentType type;

    @ManyToOne
    private MonthlyExpenseEntity monthlyExpense;

    protected PendingPaymentEntity() {
    }

    public PendingPaymentEntity(String name, BigDecimal amount, String category, PaymentType type) {
        this.name = name;
        this.amount = normalizeMoney(amount);
        this.category = category;
        this.type = type;
    }

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public void setAmount(BigDecimal amount) {
        this.amount = normalizeMoney(amount);
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public PaymentType getType() {
        return type;
    }

    public void setType(PaymentType type) {
        this.type = type;
    }

    public MonthlyExpenseEntity getMonthlyExpense() {
        return monthlyExpense;
    }

    public void setMonthlyExpense(MonthlyExpenseEntity monthlyExpense) {
        this.monthlyExpense = monthlyExpense;
    }
}
