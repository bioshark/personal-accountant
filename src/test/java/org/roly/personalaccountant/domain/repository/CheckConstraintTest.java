package org.roly.personalaccountant.domain.repository;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.roly.personalaccountant.domain.model.dto.Payment.PaymentType.FIXED;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.roly.personalaccountant.domain.model.dto.Income;
import org.roly.personalaccountant.domain.model.dto.Payment;
import org.roly.personalaccountant.domain.model.entity.RecurringPaymentTemplate;
import org.roly.personalaccountant.domain.model.services.ExpenseManager;
import org.roly.personalaccountant.domain.model.services.RecurringPaymentService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;

@SpringBootTest
class CheckConstraintTest {

    private static final LocalDate START_DATE = LocalDate.of(2025, 5, 27);
    private static final LocalDate DATE = LocalDate.of(2025, 6, 10);
    private static final YearMonth MONTH = YearMonth.of(2025, 6);

    @Autowired
    private ExpenseManager manager;

    @Autowired
    private RecurringPaymentService recurringPaymentService;

    @Autowired
    private RecurringPaymentTemplateRepository templateRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @BeforeEach
    void setUp() {
        RecurringPaymentTemplate rent = recurringPaymentService.addTemplate("Rent", BigDecimal.valueOf(900), "House", FIXED);
        manager.addNewMonthlyExpense(null, START_DATE, null, List.of(rent));
        manager.addPayment(new Payment(null, "Lunch", "Food", FIXED, BigDecimal.TEN, DATE));
        manager.addIncome(new Income(null, "Wage", DATE, BigDecimal.valueOf(3000)));
        manager.addSaving(MONTH, "Emergency", 10);
    }

    @AfterEach
    void cleanUp() {
        manager.clearExpenses();
        templateRepository.deleteAll();
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "update income_entity set income_value = -1",
            "update payment_entity set amount = -1",
            "update pending_payment_entity set amount = -1",
            "update recurring_payment_template set default_amount = -1",
            "update saving_entity set percentage = -1",
            "update saving_entity set percentage = 101",
            "update monthly_expense_entity set fixed_budget = -1",
            "update monthly_expense_entity set leisure_budget = -1",
            "update monthly_expense_entity set saving_budget = -1"
    })
    void shouldRejectInvalidValuesAtDatabaseLevel(String update) {
        assertThatThrownBy(() -> jdbcTemplate.update(update)).isInstanceOf(DataIntegrityViolationException.class);
    }
}
