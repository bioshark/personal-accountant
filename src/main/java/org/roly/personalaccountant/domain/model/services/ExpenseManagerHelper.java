package org.roly.personalaccountant.domain.model.services;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.Optional;
import org.roly.personalaccountant.domain.model.entity.MonthlyExpenseEntity;
import org.roly.personalaccountant.domain.repository.MonthlyExpenseRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

@Component
public class ExpenseManagerHelper {

    private static final String PENDING_PAYMENT_NOT_FOUND = "Pending payment not found: ";

    private final MonthlyExpenseRepository repository;

    @Autowired
    ExpenseManagerHelper(MonthlyExpenseRepository repository) {
        this.repository = repository;
    }

    public Optional<MonthlyExpenseEntity> findExpenseForDate(LocalDate date) {
        return repository.findByDateInRange(date);
    }

    public Optional<MonthlyExpenseEntity> getEntity(YearMonth yearMonth) {
        return repository.findByYearAndMonth(yearMonth.getYear(), yearMonth.getMonthValue());
    }

    public MonthlyExpenseEntity getEntityById(Long pendingId) {
        return repository.findAll().stream()
                .filter(e -> e.getPendingPayments().stream().anyMatch(p -> p.getId().equals(pendingId)))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException(PENDING_PAYMENT_NOT_FOUND + pendingId));
    }

}
