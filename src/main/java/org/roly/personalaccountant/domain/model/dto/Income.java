package org.roly.personalaccountant.domain.model.dto;

import static org.roly.personalaccountant.utils.Utils.map;
import static org.roly.personalaccountant.utils.Utils.normalizeMoney;
import static org.roly.personalaccountant.utils.Utils.validateStringFields;

import java.math.BigDecimal;
import java.time.LocalDate;

public record Income(
        Long id,
        String source,
        LocalDate date,
        BigDecimal value
) implements BaseTransaction {

    public Income {
        value = normalizeMoney(value);
        validateStringFields(map("source", source));
    }
}
