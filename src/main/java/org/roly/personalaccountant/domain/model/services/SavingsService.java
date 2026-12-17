package org.roly.personalaccountant.domain.model.services;

import static org.roly.personalaccountant.domain.model.services.ExpenseManagerHelper.requireOpen;
import static org.roly.personalaccountant.domain.model.services.ExpenseManagerHelper.toDto;
import static org.roly.personalaccountant.utils.Utils.map;
import static org.roly.personalaccountant.utils.Utils.validateNumberFields;
import static org.roly.personalaccountant.utils.Utils.validateStringFields;

import java.time.YearMonth;
import org.roly.personalaccountant.domain.model.dto.MonthlyExpenses;
import org.roly.personalaccountant.domain.model.dto.Saving;
import org.roly.personalaccountant.domain.model.entity.MonthlyExpenseEntity;
import org.roly.personalaccountant.domain.model.entity.SavingEntity;
import org.roly.personalaccountant.domain.repository.MonthlyExpenseRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SavingsService {

    private static final String EXPENSE_NOT_FOUND = "Expense not found: ";

    private final MonthlyExpenseRepository repository;
    private final ExpenseManagerHelper helper;

    @Autowired
    SavingsService(MonthlyExpenseRepository repository, ExpenseManagerHelper helper) {
        this.repository = repository;
        this.helper = helper;
    }

    @Transactional
    public MonthlyExpenseEntity addSaving(YearMonth yearMonth, String name, double percentage) {
        validateNumberFields("percentage", percentage);
        validateStringFields(map("name", name));
        MonthlyExpenseEntity entity = helper.getEntity(yearMonth)
                .orElseThrow(() -> new IllegalArgumentException(EXPENSE_NOT_FOUND + yearMonth));
        requireOpen(entity);
        MonthlyExpenses dto = toDto(entity);
        dto.getStatistics().addSaving(new Saving(null, name, percentage));
        entity.addSaving(new SavingEntity(name, percentage));
        return repository.save(entity);
    }

    @Transactional
    public MonthlyExpenseEntity removeSavingById(Long savingId) {
        MonthlyExpenseEntity entity = repository.findExpenseBySavingId(savingId)
                .orElseThrow(() -> new IllegalArgumentException("Saving not found: " + savingId));
        requireOpen(entity);
        entity.getSavings().removeIf(s -> s.getId().equals(savingId));
        return repository.save(entity);
    }

    @Transactional
    public MonthlyExpenseEntity editSaving(Long savingId, String name, double percentage) {
        validateNumberFields("percentage", percentage);
        validateStringFields(map("name", name));
        MonthlyExpenseEntity entity = repository.findExpenseBySavingId(savingId)
                .orElseThrow(() -> new IllegalArgumentException("Saving not found: " + savingId));
        requireOpen(entity);
        SavingEntity saving = entity.getSavings().stream()
                .filter(s -> s.getId().equals(savingId))
                .findFirst().orElseThrow();
        MonthlyExpenses dto = toDto(entity);
        dto.getStatistics().editSavings(savingId, name, percentage);
        saving.setName(name);
        saving.setPercentage(percentage);
        return repository.save(entity);
    }
}
