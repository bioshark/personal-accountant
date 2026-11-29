package org.roly.personalaccountant.domain.model.dto;

import java.time.LocalDate;

public record Income(
        Long id,
        String source,
        LocalDate date,
        double value
) implements BaseTransaction {

    public Income {
        if (!Double.isFinite(value) || value < 0) {
            throw new IllegalArgumentException("Can't create an income with negative amount: " + value);
        }
        if (source == null || source.isEmpty() || source.length() > 255) {
            throw new IllegalArgumentException("Source of the income should be specified in less than 255 characters");
        }
    }
}
