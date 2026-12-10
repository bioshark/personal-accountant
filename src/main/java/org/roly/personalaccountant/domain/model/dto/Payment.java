package org.roly.personalaccountant.domain.model.dto;

import static org.roly.personalaccountant.utils.Utils.map;
import static org.roly.personalaccountant.utils.Utils.normalizeMoney;
import static org.roly.personalaccountant.utils.Utils.validateStringFields;

import java.math.BigDecimal;
import java.time.LocalDate;

public record Payment(
        Long id,
        String description,
        String category,
        PaymentType type,
        BigDecimal amount,
        LocalDate date
) implements BaseTransaction {

    public Payment {
        amount = normalizeMoney(amount);
        validateStringFields(map("description", description, "category", category));
    }

    public enum PaymentType {
        DAILY,
        FIXED,
        LEISURE,
        SAVING;

        public String getDisplayName() {
            return Payment.getDisplayName(this);
        }
    }

    public boolean isFixed() {
        return type == PaymentType.FIXED;
    }

    public boolean isLeisure() {
        return type == PaymentType.LEISURE;
    }

    public boolean isSaving() {
        return type == PaymentType.SAVING;
    }

    private static String getDisplayName(Enum<?> e) {
        String name = e.name().replace('_', ' ').toLowerCase();
        return name.substring(0, 1).toUpperCase() + name.substring(1);
    }

}
