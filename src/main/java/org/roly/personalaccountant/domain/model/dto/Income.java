package org.roly.personalaccountant.domain.model.dto;

import static org.roly.personalaccountant.utils.Utils.map;
import static org.roly.personalaccountant.utils.Utils.validateFields;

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
        validateFields(map("source", source));
    }
}
