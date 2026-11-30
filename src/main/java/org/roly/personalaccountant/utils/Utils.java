package org.roly.personalaccountant.utils;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import org.roly.personalaccountant.domain.model.dto.Income;
import org.roly.personalaccountant.domain.model.dto.MonthlyExpenses;
import org.roly.personalaccountant.domain.model.dto.Payment;
import org.roly.personalaccountant.domain.model.dto.Payment.PaymentType;
import org.roly.personalaccountant.domain.model.dto.Saving;
import org.roly.personalaccountant.domain.model.entity.IncomeEntity;
import org.roly.personalaccountant.domain.model.entity.MonthlyExpenseEntity;
import org.roly.personalaccountant.domain.model.entity.PaymentEntity;
import org.roly.personalaccountant.domain.model.entity.PendingPaymentEntity;
import org.roly.personalaccountant.domain.model.entity.RecurringPaymentTemplate;
import org.roly.personalaccountant.domain.model.entity.SavingEntity;
import org.roly.personalaccountant.domain.model.services.MonthClosedException;

public class Utils {

    private static final int MAX_LENGTH = 255;

    private Utils() {
    }

    public static String initCap(String input) {
        if (input == null || input.isEmpty()) {
            return input;
        }
        return input.substring(0, 1).toUpperCase() + input.substring(1).toLowerCase();
    }

    public static void requireOpen(MonthlyExpenseEntity entity) {
        if (entity.isMonthDone()) {
            throw new MonthClosedException(YearMonth.of(entity.getYear(), entity.getMonth()));
        }
    }

    /**
     * {@code PaymentEntity} has no value-based equals, so a payment identified by its fields must be matched to the stored instance before removal.
     */
    public static boolean matches(PaymentEntity stored, Payment payment) {
        return stored.getDate().equals(payment.date())
                && stored.getType() == payment.type()
                && Objects.equals(stored.getDescription(), payment.description())
                && Objects.equals(stored.getCategory(), payment.category())
                && Double.compare(stored.getAmount(), payment.amount()) == 0;
    }

    public static void validatePaymentDateInMonth(MonthlyExpenseEntity entity, LocalDate date) {
        LocalDate start = entity.getStartDate();
        LocalDate end = effectiveEndDate(entity);
        if (date.isBefore(start) || date.isAfter(end)) {
            throw new IllegalArgumentException(
                    "Date " + date + " is outside the month range (" + start + " to " + end + ")");
        }
    }

    /**
     * Rejects DAILY templates before touching the month, so a bad selection never leaves some templates applied and others not.
     */
    public static void applyTemplates(MonthlyExpenseEntity entity, List<RecurringPaymentTemplate> templates) {
        templates.stream()
                .filter(template -> template.getType() == PaymentType.DAILY)
                .findFirst()
                .ifPresent(template -> {
                    throw new IllegalArgumentException("Daily recurring payment cannot be pulled into a month: " + template.getName());
                });
        for (RecurringPaymentTemplate template : templates) {
            PendingPaymentEntity pending = new PendingPaymentEntity(
                    template.getName(), template.getDefaultAmount(), template.getCategory(), template.getType());
            entity.addPendingPayment(pending);
            entity.adjustBudget(pending);
        }
    }

    public static MonthlyExpenses toDto(MonthlyExpenseEntity entity) {
        MonthlyExpenses dto = getMonthlyExpenses(entity);
        dto.setDone(entity.isMonthDone());
        for (SavingEntity saving : entity.getSavings()) {
            dto.getStatistics().addSaving(new Saving(saving.getId(), saving.getName(), saving.getPercentage()));
        }
        for (LocalDate doneDay : entity.getDoneDays()) {
            var stats = dto.getStatistics().getDailyPayments().get(doneDay);
            if (stats != null) {
                stats.setDayDone(true);
            }
        }
        return dto;
    }

    public static void validateFields(Map<String, String> fields) {
        fields.entrySet().stream()
                .filter(entry -> entry.getValue() == null
                        || entry.getValue().isEmpty()
                        || entry.getValue().length() > MAX_LENGTH
                ).findFirst()
                .ifPresent(entry -> {
                    throw new IllegalArgumentException(
                            entry.getKey() + " must be specified and contain at most " + MAX_LENGTH + " characters");
                });
    }

    public static Map<String, String> map(Object... kvs) {
        Map<String, String> map = new HashMap<>();

        for (int i = 0; i < kvs.length; i += 2) {
            map.put((String) kvs[i], (String) kvs[i + 1]);
        }

        return map;
    }


    public static PendingPaymentEntity getPendingFromEntity(Long pendingId, MonthlyExpenseEntity entity) {
        return entity.getPendingPayments().stream()
                .filter(p -> p.getId().equals(pendingId))
                .findFirst().orElseThrow();
    }

    public static void valueCheck(String value, String entity) {
        if (value == null || value.isEmpty() || value.length() > MAX_LENGTH) {
            throw new IllegalArgumentException(entity + " should be specified in less than 255 characters");
        }
    }

    private static MonthlyExpenses getMonthlyExpenses(MonthlyExpenseEntity entity) {
        MonthlyExpenses dto = new MonthlyExpenses(
                entity.getExpenseName(),
                entity.getStartDate(),
                entity.getEndDate());
        for (IncomeEntity income : entity.getIncomes()) {
            dto.addIncome(new Income(income.getId(), income.getSource(), income.getDate(), income.getValue()));
        }
        for (PaymentEntity payment : entity.getPayments()) {
            dto.addPayment(new Payment(payment.getId(), payment.getDescription(), payment.getCategory(), payment.getType(), payment.getAmount(),
                    payment.getDate()));
        }
        return dto;
    }

    private static LocalDate effectiveEndDate(MonthlyExpenseEntity entity) {
        return entity.getEndDate() != null
                ? entity.getEndDate()
                : PaymentsGenerator.resolveEndDate(entity.getStartDate(), null);
    }


}
