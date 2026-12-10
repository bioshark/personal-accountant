package org.roly.personalaccountant.domain.model.entity;

import static org.roly.personalaccountant.utils.Utils.map;
import static org.roly.personalaccountant.utils.Utils.normalizeMoney;
import static org.roly.personalaccountant.utils.Utils.validateStringFields;

import jakarta.persistence.CheckConstraint;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import java.math.BigDecimal;
import org.roly.personalaccountant.domain.model.dto.Payment.PaymentType;

@Entity
public class RecurringPaymentTemplate {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String name;

    @Column(
            name = "default_amount",
            precision = 19,
            scale = 2,
            nullable = false,
            check = @CheckConstraint(
                    name = "chk_template_default_amount_non_negative",
                    constraint = "default_amount >= 0"
            )
    )
    private BigDecimal defaultAmount;

    private String category;

    @Enumerated(EnumType.STRING)
    private PaymentType type;

    protected RecurringPaymentTemplate() {
    }

    public RecurringPaymentTemplate(String name, BigDecimal defaultAmount, String category, PaymentType type) {
        validateStringFields(map("name", name, "category", category));
        this.name = name;
        this.defaultAmount = normalizeMoney(defaultAmount);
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

    public BigDecimal getDefaultAmount() {
        return defaultAmount;
    }

    public void setDefaultAmount(BigDecimal defaultAmount) {
        this.defaultAmount = normalizeMoney(defaultAmount);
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
}
