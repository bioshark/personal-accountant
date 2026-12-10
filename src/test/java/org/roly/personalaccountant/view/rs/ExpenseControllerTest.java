package org.roly.personalaccountant.view.rs;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.roly.personalaccountant.domain.model.dto.Payment.PaymentType.DAILY;
import static org.roly.personalaccountant.domain.model.dto.Payment.PaymentType.LEISURE;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.roly.personalaccountant.domain.model.dto.Income;
import org.roly.personalaccountant.domain.model.dto.Payment;
import org.roly.personalaccountant.domain.model.entity.MonthlyExpenseEntity;
import org.roly.personalaccountant.domain.model.services.ExpenseManager;
import org.roly.personalaccountant.view.rs.controller.ExpenseController;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

@ExtendWith(MockitoExtension.class)
class ExpenseControllerTest {

    private static final LocalDate START_DATE = LocalDate.of(2025, 5, 27);
    private static final LocalDate TRANSACTION_DATE = LocalDate.of(2025, 6, 10);
    private static final String EXPENSE_NAME = "June 2025";
    private static final YearMonth MONTH = YearMonth.of(2025, 6);

    @Mock
    private ExpenseManager expenseManager;

    @InjectMocks
    private ExpenseController expenseController;

    @Test
    void shouldReturnCreatedWhenMonthIsGenerated() {
        ResponseEntity<Void> response = expenseController.generateNewExpense(EXPENSE_NAME, START_DATE, null);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(response.getBody()).isNull();
        verify(expenseManager).addNewMonthlyExpense(EXPENSE_NAME, START_DATE, null, List.of());
    }

    @Test
    void shouldReturnOkWhenExpenseIsDeleted() {
        when(expenseManager.deleteMonthlyExpense(MONTH)).thenReturn(true);

        ResponseEntity<Void> response = expenseController.deleteExpense(MONTH);

        assertOk(response);
        verify(expenseManager).deleteMonthlyExpense(MONTH);
    }

    @Test
    void shouldReturnNotFoundWhenExpenseToDeleteDoesNotExist() {
        when(expenseManager.deleteMonthlyExpense(MONTH)).thenReturn(false);

        ResponseEntity<Void> response = expenseController.deleteExpense(MONTH);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(response.getBody()).isNull();
        verify(expenseManager).deleteMonthlyExpense(MONTH);
    }

    @Test
    void shouldAddIncome() {
        MonthlyExpenseEntity entity = mock(MonthlyExpenseEntity.class);
        Income income = new Income(null, "Wage", TRANSACTION_DATE, BigDecimal.valueOf(3000));
        when(expenseManager.addIncome(income)).thenReturn(entity);

        ResponseEntity<Void> response = expenseController.addIncome("Wage", TRANSACTION_DATE, BigDecimal.valueOf(3000));

        assertOk(response);
        verify(expenseManager).addIncome(income);
    }

    @Test
    void shouldRemoveIncome() {
        MonthlyExpenseEntity entity = mock(MonthlyExpenseEntity.class);
        Income income = new Income(null, "Wage", TRANSACTION_DATE, BigDecimal.valueOf(3000));
        when(expenseManager.removeIncome(income)).thenReturn(entity);

        ResponseEntity<Void> response = expenseController.removeIncome("Wage", TRANSACTION_DATE, BigDecimal.valueOf(3000));

        assertOk(response);
        verify(expenseManager).removeIncome(income);
    }

    @Test
    void shouldEditIncome() {
        MonthlyExpenseEntity entity = mock(MonthlyExpenseEntity.class);
        when(expenseManager.editIncome(7L, "Wage", TRANSACTION_DATE, BigDecimal.valueOf(3200))).thenReturn(entity);

        ResponseEntity<Void> response = expenseController.editIncome(7L, "Wage", TRANSACTION_DATE, BigDecimal.valueOf(3200));

        assertOk(response);
        verify(expenseManager).editIncome(7L, "Wage", TRANSACTION_DATE, BigDecimal.valueOf(3200));
    }

    @Test
    void shouldAddPayment() {
        MonthlyExpenseEntity entity = mock(MonthlyExpenseEntity.class);
        Payment payment = new Payment(null, "Lunch", "Food", DAILY, BigDecimal.valueOf(12.5), TRANSACTION_DATE);
        when(expenseManager.addPayment(payment)).thenReturn(entity);

        ResponseEntity<Void> response = expenseController.addPayment("Lunch", "Food", DAILY, BigDecimal.valueOf(12.5), TRANSACTION_DATE);

        assertOk(response);
        verify(expenseManager).addPayment(payment);
    }

    @Test
    void shouldRemovePayment() {
        MonthlyExpenseEntity entity = mock(MonthlyExpenseEntity.class);
        Payment payment = new Payment(null, "Lunch", "Food", DAILY, BigDecimal.valueOf(12.5), TRANSACTION_DATE);
        when(expenseManager.removePayment(payment)).thenReturn(entity);

        ResponseEntity<Void> response = expenseController.removePayment("Lunch", "Food", DAILY, BigDecimal.valueOf(12.5), TRANSACTION_DATE);

        assertOk(response);
        verify(expenseManager).removePayment(payment);
    }

    @Test
    void shouldEditPayment() {
        MonthlyExpenseEntity entity = mock(MonthlyExpenseEntity.class);
        when(expenseManager.editPayment(8L, "Dinner", TRANSACTION_DATE, BigDecimal.valueOf(35), LEISURE, "Restaurant")).thenReturn(entity);

        ResponseEntity<Void> response = expenseController.editPayment(8L, "Dinner", "Restaurant", LEISURE, BigDecimal.valueOf(35), TRANSACTION_DATE);

        assertOk(response);
        verify(expenseManager).editPayment(8L, "Dinner", TRANSACTION_DATE, BigDecimal.valueOf(35), LEISURE, "Restaurant");
    }

    @Test
    void shouldAddSaving() {
        MonthlyExpenseEntity entity = mock(MonthlyExpenseEntity.class);
        when(expenseManager.addSaving(MONTH, "Emergency", 25.0)).thenReturn(entity);

        ResponseEntity<Void> response = expenseController.addSaving(MONTH, "Emergency", 25.0);

        assertOk(response);
        verify(expenseManager).addSaving(MONTH, "Emergency", 25.0);
    }

    @Test
    void shouldRemoveSaving() {
        MonthlyExpenseEntity entity = mock(MonthlyExpenseEntity.class);
        when(expenseManager.removeSavingById(42L)).thenReturn(entity);

        ResponseEntity<Void> response = expenseController.removeSaving(42L);

        assertOk(response);
        verify(expenseManager).removeSavingById(42L);
    }

    @Test
    void shouldEditSaving() {
        MonthlyExpenseEntity entity = mock(MonthlyExpenseEntity.class);
        when(expenseManager.editSaving(42L, "Emergency", 30.0)).thenReturn(entity);

        ResponseEntity<Void> response = expenseController.editSaving(42L, "Emergency", 30.0);

        assertOk(response);
        verify(expenseManager).editSaving(42L, "Emergency", 30.0);
    }

    private void assertOk(ResponseEntity<Void> response) {
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isNull();
    }
}
