package org.roly.personalaccountant.domain.model.dto;

import java.math.BigDecimal;
import java.math.RoundingMode;

public class Saving {

    private final Long id;
    private String name;
    private double percentage;
    private BigDecimal value = BigDecimal.ZERO;

    public Saving(Long id, String name, double percentage) {
        this.id = id;
        this.name = name;
        this.percentage = percentage;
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

    public double getPercentage() {
        return percentage;
    }

    public void setPercentage(double percentage) {
        this.percentage = percentage;
    }

    public void calculateValue(BigDecimal earnings) {
        this.value = earnings.multiply(BigDecimal.valueOf(this.percentage))
                .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
    }

    public BigDecimal getValue() {
        return value;
    }
}
