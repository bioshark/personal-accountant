package org.roly.personalaccountant.view.web;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.Mockito;
import org.roly.personalaccountant.domain.model.dto.MonthSummary;
import org.roly.personalaccountant.domain.model.dto.MonthlyExpenses;
import org.roly.personalaccountant.domain.model.dto.OverallSumsTracker;
import org.roly.personalaccountant.domain.model.dto.Payment;
import org.roly.personalaccountant.domain.model.dto.Payment.PaymentType;
import org.roly.personalaccountant.domain.model.dto.Percentages;
import org.roly.personalaccountant.domain.model.entity.MonthlyExpenseEntity;
import org.roly.personalaccountant.domain.model.services.CategoryService;
import org.roly.personalaccountant.domain.model.services.ExpenseManager;
import org.roly.personalaccountant.domain.model.services.MonthClosedException;
import org.roly.personalaccountant.domain.model.services.RecurringPaymentService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(ExpenseWebController.class)
class ExpenseWebControllerTest {

    private static final YearMonth DETAIL_MONTH = YearMonth.of(2026, 11);
    private static final YearMonth MISSING_MONTH = YearMonth.of(2026, 10);
    private static final String REFERER = "/month/2026-11";
    private static final LocalDate PAYMENT_DATE = LocalDate.of(2026, 11, 10);

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ExpenseManager expenseManager;

    @MockitoBean
    private RecurringPaymentService recurringPaymentService;

    @MockitoBean
    private CategoryService categoryService;

    @Test
    void shouldRenderMonthSummariesGroupedByYearOnOverview() throws Exception {
        MonthSummary summary = new MonthSummary(DETAIL_MONTH, "November 2026", LocalDate.of(2026, 10, 27), LocalDate.of(2026, 11, 26), true,
                BigDecimal.valueOf(3000), BigDecimal.valueOf(1200), new BigDecimal("-12.50"));
        when(expenseManager.getMonthSummaries()).thenReturn(List.of(summary));

        mockMvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(view().name("index"))
                .andExpect(model().attribute("expensesByYear", Map.of(2026, List.of(summary))))
                .andExpect(content().string(containsString("November 2026")))
                .andExpect(content().string(containsString("3000.00")))
                .andExpect(content().string(containsString("1200.00")))
                .andExpect(content().string(containsString("-12.50")))
                .andExpect(content().string(containsString("border-danger")));
    }

    @Test
    void shouldPopulateDetailModel() throws Exception {
        MonthlyExpenses expense = Mockito.mock(MonthlyExpenses.class);
        LocalDate today = LocalDate.now(ZoneId.systemDefault());
        stubDetail(expense, today.minusDays(1), today.plusDays(1));
        when(expenseManager.getProjectedSpending(DETAIL_MONTH)).thenReturn(BigDecimal.valueOf(75));

        mockMvc.perform(get("/month/" + DETAIL_MONTH))
                .andExpect(status().isOk())
                .andExpect(view().name("detail"))
                .andExpect(model().attribute("expense", expense))
                .andExpect(model().attribute("projectedSpendings", BigDecimal.valueOf(75)))
                .andExpect(model().attribute("projectedCashLeft", BigDecimal.valueOf(125)))
                .andExpect(model().attribute("defaultDate", today))
                .andExpect(model().attribute("categories", List.of("Food", "Bills")));

        verify(categoryService).listActive();
    }

    @ParameterizedTest
    @MethodSource("defaultDateCases")
    void shouldClampDetailDefaultDateToMonthRange(LocalDate startDate, LocalDate endDate, LocalDate expectedDate) throws Exception {
        MonthlyExpenses expense = Mockito.mock(MonthlyExpenses.class);
        stubDetail(expense, startDate, endDate);

        mockMvc.perform(get("/month/" + DETAIL_MONTH))
                .andExpect(status().isOk())
                .andExpect(model().attribute("defaultDate", expectedDate));
    }

    @Test
    void shouldRedirectHomeWithErrorWhenMonthDoesNotExist() throws Exception {
        when(expenseManager.getExpense(MISSING_MONTH)).thenReturn(null);

        mockMvc.perform(get("/month/" + MISSING_MONTH))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/"))
                .andExpect(flash().attribute("error", "No month exists for " + MISSING_MONTH));
    }

    @Test
    void shouldRejectDailyBudgetAdjustment() throws Exception {
        doThrow(new IllegalArgumentException("No budget for type"))
                .when(expenseManager).adjustBudget(DETAIL_MONTH, PaymentType.DAILY, BigDecimal.valueOf(100));

        mockMvc.perform(post("/month/adjustbudget/" + DETAIL_MONTH)
                        .param("type", "DAILY")
                        .param("value", "100"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/month/" + DETAIL_MONTH))
                .andExpect(flash().attribute("error", "No budget for type"));

        verify(expenseManager).adjustBudget(DETAIL_MONTH, PaymentType.DAILY, BigDecimal.valueOf(100));
    }

    @Test
    void shouldAddPaymentAndRememberCategory() throws Exception {
        MonthlyExpenseEntity entity = monthEntity();
        Payment payment = new Payment(null, "Lunch", "Food", PaymentType.DAILY, BigDecimal.valueOf(12.5), PAYMENT_DATE);
        when(expenseManager.addPayment(payment)).thenReturn(entity);

        mockMvc.perform(post("/month/addpayment")
                        .param("description", "Lunch")
                        .param("category", "Food")
                        .param("type", "DAILY")
                        .param("amount", "12.5")
                        .param("date", PAYMENT_DATE.toString()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/month/2026-11"));

        verify(expenseManager).addPayment(payment);
        verify(categoryService).addIfAbsent("Food");
    }

    @Test
    void shouldEditPaymentAndRememberCategory() throws Exception {
        MonthlyExpenseEntity entity = monthEntity();
        when(expenseManager.editPayment(7L, "Dinner", PAYMENT_DATE, BigDecimal.valueOf(20), PaymentType.FIXED, "Restaurant"))
                .thenReturn(entity);

        mockMvc.perform(post("/month/editpayment/7")
                        .param("description", "Dinner")
                        .param("category", "Restaurant")
                        .param("type", "FIXED")
                        .param("amount", "20")
                        .param("date", PAYMENT_DATE.toString()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/month/2026-11"));

        verify(expenseManager).editPayment(7L, "Dinner", PAYMENT_DATE, BigDecimal.valueOf(20), PaymentType.FIXED, "Restaurant");
        verify(categoryService).addIfAbsent("Restaurant");
    }

    @Test
    void shouldRedirectBackWithErrorWhenAddingPaymentOutsideMonth() throws Exception {
        when(expenseManager.addPayment(any(Payment.class))).thenThrow(new IllegalArgumentException("Date outside month"));

        mockMvc.perform(post("/month/addpayment")
                        .param("description", "Lunch")
                        .param("category", "Food")
                        .param("type", "DAILY")
                        .param("amount", "12.5")
                        .param("date", PAYMENT_DATE.toString())
                        .header("Referer", REFERER))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl(REFERER))
                .andExpect(flash().attribute("error", "Date outside month"));

        verify(categoryService, never()).addIfAbsent(any());
    }

    @Test
    void shouldRedirectBackWithErrorWhenAmountIsNotANumber() throws Exception {
        mockMvc.perform(post("/month/addpayment")
                        .param("description", "Lunch")
                        .param("category", "Food")
                        .param("type", "DAILY")
                        .param("amount", "abc")
                        .param("date", PAYMENT_DATE.toString())
                        .header("Referer", REFERER))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl(REFERER))
                .andExpect(flash().attribute("error", "Invalid value for parameter amount"));

        verify(expenseManager, never()).addPayment(any());
    }

    @Test
    void shouldRedirectBackWithErrorWhenEditingUnknownPayment() throws Exception {
        when(expenseManager.editPayment(999L, "Dinner", PAYMENT_DATE, BigDecimal.valueOf(20), PaymentType.FIXED, "Restaurant"))
                .thenThrow(new IllegalArgumentException("Payment not found"));

        mockMvc.perform(post("/month/editpayment/999")
                        .param("description", "Dinner")
                        .param("category", "Restaurant")
                        .param("type", "FIXED")
                        .param("amount", "20")
                        .param("date", PAYMENT_DATE.toString())
                        .header("Referer", REFERER))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl(REFERER))
                .andExpect(flash().attribute("error", "Payment not found"));

        verify(categoryService, never()).addIfAbsent(any());
    }

    @Test
    void shouldRedirectBackWithErrorWhenEditedIncomeIsRejected() throws Exception {
        LocalDate date = LocalDate.of(2026, 12, 1);
        when(expenseManager.editIncome(1L, "Wage", date, BigDecimal.valueOf(100))).thenThrow(new IllegalArgumentException("Date outside month"));

        mockMvc.perform(post("/month/editincome/1")
                        .param("source", "Wage")
                        .param("date", date.toString())
                        .param("value", "100")
                        .header("Referer", REFERER))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl(REFERER))
                .andExpect(flash().attribute("error", "Date outside month"));
    }

    @Test
    void shouldRedirectBackWithErrorWhenUnknownIncomeIsRemoved() throws Exception {
        when(expenseManager.removeIncomeById(999L)).thenThrow(new IllegalArgumentException("Income not found"));

        mockMvc.perform(post("/month/removeincome/999").header("Referer", REFERER))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl(REFERER))
                .andExpect(flash().attribute("error", "Income not found"));
    }

    @Test
    void shouldRedirectBackWithErrorWhenPendingPaymentDateIsOutsideMonth() throws Exception {
        LocalDate date = LocalDate.of(2026, 12, 1);
        when(expenseManager.payPendingPayment(4L, date, BigDecimal.valueOf(50))).thenThrow(new IllegalArgumentException("Date outside month"));

        mockMvc.perform(post("/month/paypending/4")
                        .param("date", date.toString())
                        .param("amount", "50")
                        .header("Referer", REFERER))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl(REFERER))
                .andExpect(flash().attribute("error", "Date outside month"));
    }

    @Test
    void shouldRedirectBackWithErrorWhenSkippingPendingPaymentIsRejected() throws Exception {
        when(expenseManager.removePendingPayment(1L)).thenThrow(new IllegalArgumentException("remaining budget is negative"));

        mockMvc.perform(post("/month/skippending/1")
                        .header("Referer", REFERER))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl(REFERER))
                .andExpect(flash().attribute("error", "remaining budget is negative"));
    }

    @Test
    void shouldRedirectBackAfterTogglingMonthDone() throws Exception {
        mockMvc.perform(post("/month/toggledone/" + DETAIL_MONTH).header("Referer", REFERER))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl(REFERER));

        verify(expenseManager).toggleMonthDone(DETAIL_MONTH);
    }

    @Test
    void shouldRedirectBackWithErrorWhenTogglingUnknownMonth() throws Exception {
        doThrow(new IllegalArgumentException("Expense not found: " + DETAIL_MONTH))
                .when(expenseManager).toggleMonthDone(DETAIL_MONTH);

        mockMvc.perform(post("/month/toggledone/" + DETAIL_MONTH).header("Referer", REFERER))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl(REFERER))
                .andExpect(flash().attribute("error", "Expense not found: " + DETAIL_MONTH));
    }

    @Test
    void shouldRedirectBackWithErrorWhenMutationTargetsClosedMonth() throws Exception {
        doThrow(new MonthClosedException(DETAIL_MONTH))
                .when(expenseManager).adjustBudget(DETAIL_MONTH, PaymentType.FIXED, BigDecimal.valueOf(100));

        mockMvc.perform(post("/month/adjustbudget/" + DETAIL_MONTH)
                        .param("type", "FIXED")
                        .param("value", "100")
                        .header("Referer", REFERER))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl(REFERER))
                .andExpect(flash().attribute("error", "Month 2026-11 is marked as done; reopen it before making changes"));
    }

    @Test
    void shouldRenderClosedMonthWithoutVisibleMutationButtons() throws Exception {
        LocalDate startDate = LocalDate.of(2026, 11, 1);
        LocalDate endDate = LocalDate.of(2026, 11, 30);
        MonthlyExpenses closedExpense = new MonthlyExpenses("Closed month", startDate, endDate);
        closedExpense.setDone(true);
        when(expenseManager.getExpense(DETAIL_MONTH)).thenReturn(closedExpense);
        when(expenseManager.getPendingPayments(DETAIL_MONTH)).thenReturn(List.of());
        when(expenseManager.getTotalPendingPayments(DETAIL_MONTH)).thenReturn(BigDecimal.ZERO);
        when(expenseManager.getFixedBudget(DETAIL_MONTH)).thenReturn(BigDecimal.ZERO);
        when(expenseManager.getLeisureBudget(DETAIL_MONTH)).thenReturn(BigDecimal.ZERO);
        when(expenseManager.getSavingBudget(DETAIL_MONTH)).thenReturn(BigDecimal.ZERO);
        when(expenseManager.getProjectedSpending(DETAIL_MONTH)).thenReturn(BigDecimal.ZERO);
        when(recurringPaymentService.getPullableTemplates()).thenReturn(List.of());
        when(recurringPaymentService.getPullableTemplatesByType()).thenReturn(Map.of());
        when(categoryService.listActive()).thenReturn(List.of());

        mockMvc.perform(get("/month/" + DETAIL_MONTH))
                .andExpect(status().isOk())
                .andExpect(view().name("detail"))
                .andExpect(model().attribute("expense", closedExpense))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("This month is closed")))
                .andExpect(content().string(org.hamcrest.Matchers.not(org.hamcrest.Matchers.containsString("+ Add Payment"))))
                .andExpect(content().string(org.hamcrest.Matchers.not(org.hamcrest.Matchers.containsString("Mark month as done"))));
    }

    private void stubDetail(MonthlyExpenses expense, LocalDate startDate, LocalDate endDate) {
        OverallSumsTracker statistics = Mockito.mock(OverallSumsTracker.class);
        when(expenseManager.getExpense(DETAIL_MONTH)).thenReturn(expense);
        when(expense.getStatistics()).thenReturn(statistics);
        when(expense.getStartDate()).thenReturn(startDate);
        when(expense.getEndDate()).thenReturn(endDate);
        when(statistics.getCashTotal()).thenReturn(BigDecimal.valueOf(200));
        when(statistics.getCashLeft()).thenReturn(BigDecimal.ZERO);
        when(statistics.getFixedExpenseTotal()).thenReturn(BigDecimal.ZERO);
        when(statistics.getDailyExpenseTotal()).thenReturn(BigDecimal.ZERO);
        when(statistics.getLeisureExpenseTotal()).thenReturn(BigDecimal.ZERO);
        when(statistics.getSavingExpenseTotal()).thenReturn(BigDecimal.ZERO);
        when(statistics.getCoreTotal()).thenReturn(BigDecimal.ZERO);
        when(statistics.getWantTotal()).thenReturn(BigDecimal.ZERO);
        when(statistics.getSaveTotal()).thenReturn(BigDecimal.ZERO);
        when(statistics.getTotalDailyAllocation()).thenReturn(BigDecimal.ZERO);
        when(statistics.getTotalDailyDiff()).thenReturn(BigDecimal.ZERO);
        when(statistics.getDailyPayments()).thenReturn(Map.of());
        when(statistics.getSavings()).thenReturn(List.of());
        when(statistics.getPercentages()).thenReturn(new Percentages());
        when(expenseManager.getPendingPayments(DETAIL_MONTH)).thenReturn(List.of());
        when(expenseManager.getTotalPendingPayments(DETAIL_MONTH)).thenReturn(BigDecimal.valueOf(20));
        when(expenseManager.getFixedBudget(DETAIL_MONTH)).thenReturn(BigDecimal.valueOf(100));
        when(expenseManager.getLeisureBudget(DETAIL_MONTH)).thenReturn(BigDecimal.valueOf(50));
        when(expenseManager.getSavingBudget(DETAIL_MONTH)).thenReturn(BigDecimal.valueOf(25));
        when(expenseManager.getProjectedSpending(DETAIL_MONTH)).thenReturn(BigDecimal.valueOf(75));
        when(recurringPaymentService.getPullableTemplates()).thenReturn(List.of());
        when(recurringPaymentService.getPullableTemplatesByType()).thenReturn(Map.of());
        when(categoryService.listActive()).thenReturn(List.of("Food", "Bills"));
    }

    private MonthlyExpenseEntity monthEntity() {
        return new MonthlyExpenseEntity(2026, 11, LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 30), "November");
    }

    private static Stream<Arguments> defaultDateCases() {
        LocalDate today = LocalDate.now(ZoneId.systemDefault());
        return Stream.of(
                Arguments.of(today.plusDays(1), today.plusDays(10), today.plusDays(1)),
                Arguments.of(today.minusDays(10), today.minusDays(1), today.minusDays(1)),
                Arguments.of(today.minusDays(1), today.plusDays(1), today));
    }
}
