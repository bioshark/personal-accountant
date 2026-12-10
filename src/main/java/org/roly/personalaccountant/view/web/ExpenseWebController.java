package org.roly.personalaccountant.view.web;

import jakarta.servlet.http.HttpServletRequest;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneId;
import java.util.Comparator;
import java.util.List;
import org.roly.personalaccountant.domain.model.dto.Income;
import org.roly.personalaccountant.domain.model.dto.MonthlyExpenses;
import org.roly.personalaccountant.domain.model.dto.Payment;
import org.roly.personalaccountant.domain.model.dto.Payment.PaymentType;
import org.roly.personalaccountant.domain.model.entity.MonthlyExpenseEntity;
import org.roly.personalaccountant.domain.model.entity.RecurringPaymentTemplate;
import org.roly.personalaccountant.domain.model.services.CategoryService;
import org.roly.personalaccountant.domain.model.services.ExpenseManager;
import org.roly.personalaccountant.domain.model.services.MonthClosedException;
import org.roly.personalaccountant.domain.model.services.RecurringPaymentService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.web.servlet.support.RequestContextUtils;

@Controller
public class ExpenseWebController {

    private static final String REDIRECT = "redirect:/";
    private static final String REDIRECT_MONTH = "redirect:/month/";
    private static final String ERROR = "error";
    private final ExpenseManager expenseManager;
    private final RecurringPaymentService recurringPaymentService;
    private final CategoryService categoryService;

    @Autowired
    public ExpenseWebController(ExpenseManager expenseManager, RecurringPaymentService recurringPaymentService, CategoryService categoryService) {
        this.expenseManager = expenseManager;
        this.recurringPaymentService = recurringPaymentService;
        this.categoryService = categoryService;
    }

    @GetMapping("/")
    public String index(Model model) {
        var expenses = expenseManager.getExpenses().values().stream()
                .sorted(Comparator.comparing(MonthlyExpenses::getStartDate))
                .toList();
        var expensesByYear = expenses.stream()
                .collect(java.util.stream.Collectors.groupingBy(
                        e -> e.getYearMonth().getYear(),
                        java.util.TreeMap::new,
                        java.util.stream.Collectors.toList()));
        model.addAttribute("expenses", expenses);
        model.addAttribute("expensesByYear", expensesByYear);
        model.addAttribute("recurringTemplates", recurringPaymentService.getPullableTemplates());
        model.addAttribute("recurringByType", recurringPaymentService.getPullableTemplatesByType());
        return "index";
    }

    @GetMapping("/month/{yearMonth}")
    public String detail(@PathVariable YearMonth yearMonth, Model model, RedirectAttributes redirectAttributes) {
        MonthlyExpenses expense = expenseManager.getExpense(yearMonth);
        if (expense == null) {
            redirectAttributes.addFlashAttribute(ERROR, "No month exists for " + yearMonth);
            return REDIRECT;
        }
        model.addAttribute("expense", expense);
        model.addAttribute("pendingPayments", expenseManager.getPendingPayments(yearMonth));
        model.addAttribute("totalPendingPayments", expenseManager.getTotalPendingPayments(yearMonth));
        model.addAttribute("fixedBudget", expenseManager.getFixedBudget(yearMonth));
        model.addAttribute("leisureBudget", expenseManager.getLeisureBudget(yearMonth));
        model.addAttribute("savingBudget", expenseManager.getSavingBudget(yearMonth));
        BigDecimal projectedSpendings = expenseManager.getProjectedSpending(yearMonth);
        BigDecimal totalIncome = expense.getStatistics().getCashTotal();
        model.addAttribute("projectedSpendings", projectedSpendings);
        model.addAttribute("projectedCashLeft", totalIncome.subtract(projectedSpendings));
        model.addAttribute("recurringTemplates", recurringPaymentService.getPullableTemplates());
        model.addAttribute("recurringByType", recurringPaymentService.getPullableTemplatesByType());
        model.addAttribute("defaultDate", defaultDateFor(expense));
        model.addAttribute("categories", categoryService.listActive());
        return "detail";
    }

    private String redirectBack(String referer) {
        return "redirect:" + (referer != null && !referer.isBlank() ? referer : "/");
    }

    @ExceptionHandler(MonthClosedException.class)
    public String handleMonthClosed(MonthClosedException e, HttpServletRequest request) {
        RequestContextUtils.getOutputFlashMap(request).put(ERROR, e.getMessage());
        return redirectBack(request.getHeader("Referer"));
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public String handleTypeMismatch(MethodArgumentTypeMismatchException e, HttpServletRequest request) {
        RequestContextUtils.getOutputFlashMap(request).put(ERROR, "Invalid value for parameter " + e.getName());
        return redirectBack(request.getHeader("Referer"));
    }

    /**
     * Default date to pre-fill in the "add" forms: today when it falls within the month's range, otherwise the closest boundary (start or end).
     */
    private LocalDate defaultDateFor(MonthlyExpenses expense) {
        LocalDate today = LocalDate.now(ZoneId.systemDefault());
        LocalDate start = expense.getStartDate();
        LocalDate end = expense.getEndDate();
        if (today.isBefore(start)) {
            return start;
        }
        if (today.isAfter(end)) {
            return end;
        }
        return today;
    }

    @PostMapping("/month/addincome")
    public String addIncome(@RequestParam String source, @RequestParam LocalDate date,
            @RequestParam BigDecimal value, @RequestHeader(value = "Referer", required = false) String referer,
            RedirectAttributes redirectAttributes) {
        try {
            MonthlyExpenseEntity entity = expenseManager.addIncome(new Income(null, source, date, value));
            YearMonth ym = YearMonth.of(entity.getYear(), entity.getMonth());
            return REDIRECT_MONTH + ym;
        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute(ERROR, e.getMessage());
            return redirectBack(referer);
        }
    }

    @PostMapping("/month/removeincome/{incomeId}")
    public String removeIncome(@PathVariable Long incomeId,
            @RequestHeader(value = "Referer", required = false) String referer,
            RedirectAttributes redirectAttributes) {
        try {
            MonthlyExpenseEntity entity = expenseManager.removeIncomeById(incomeId);
            YearMonth ym = YearMonth.of(entity.getYear(), entity.getMonth());
            return REDIRECT_MONTH + ym;
        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute(ERROR, e.getMessage());
            return redirectBack(referer);
        }
    }

    @PostMapping("/month/editincome/{incomeId}")
    public String editIncome(@PathVariable Long incomeId,
            @RequestParam String source,
            @RequestParam LocalDate date,
            @RequestParam BigDecimal value,
            @RequestHeader(value = "Referer", required = false) String referer,
            RedirectAttributes redirectAttributes) {
        YearMonth ym;
        try {
            MonthlyExpenseEntity entity = expenseManager.editIncome(incomeId, source, date, value);
            ym = YearMonth.of(entity.getYear(), entity.getMonth());
        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute(ERROR, e.getMessage());
            return redirectBack(referer);
        }
        return REDIRECT_MONTH + ym;
    }

    @PostMapping("/month/generate")
    public String generateExpense(@RequestParam(required = false) String expenseName, @RequestParam LocalDate startDate,
            @RequestParam(required = false) LocalDate endDate,
            @RequestParam(required = false) List<Long> templateIds,
            RedirectAttributes redirectAttributes) {
        try {
            expenseManager.addNewMonthlyExpense(expenseName, startDate, endDate, selectedTemplates(templateIds));
        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute(ERROR, e.getMessage());
        }
        return REDIRECT;
    }

    private List<RecurringPaymentTemplate> selectedTemplates(List<Long> templateIds) {
        if (templateIds == null || templateIds.isEmpty()) {
            return List.of();
        }
        return recurringPaymentService.getAllTemplates().stream()
                .filter(t -> templateIds.contains(t.getId()))
                .toList();
    }

    @PostMapping("/month/addpayment")
    public String addPayment(@RequestParam String description, @RequestParam String category,
            @RequestParam PaymentType type, @RequestParam BigDecimal amount, @RequestParam LocalDate date,
            @RequestHeader(value = "Referer", required = false) String referer,
            RedirectAttributes redirectAttributes) {
        try {
            MonthlyExpenseEntity entity = expenseManager.addPayment(new Payment(null, description, category, type, amount, date));
            categoryService.addIfAbsent(category);
            YearMonth ym = YearMonth.of(entity.getYear(), entity.getMonth());
            return REDIRECT_MONTH + ym;
        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute(ERROR, e.getMessage());
            return redirectBack(referer);
        }
    }

    @PostMapping("/month/removepayment/{paymentId}")
    public String removePayment(@PathVariable Long paymentId,
            @RequestHeader(value = "Referer", required = false) String referer,
            RedirectAttributes redirectAttributes) {
        try {
            MonthlyExpenseEntity entity = expenseManager.removePaymentById(paymentId);
            YearMonth ym = YearMonth.of(entity.getYear(), entity.getMonth());
            return REDIRECT_MONTH + ym;
        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute(ERROR, e.getMessage());
            return redirectBack(referer);
        }
    }

    @PostMapping("/month/editpayment/{paymentId}")
    public String editPayment(@PathVariable Long paymentId, @RequestParam String description,
            @RequestParam String category, @RequestParam PaymentType type,
            @RequestParam BigDecimal amount, @RequestParam LocalDate date,
            @RequestHeader(value = "Referer", required = false) String referer,
            RedirectAttributes redirectAttributes) {
        try {
            MonthlyExpenseEntity entity = expenseManager.editPayment(paymentId, description, date, amount, type, category);
            categoryService.addIfAbsent(category);
            YearMonth ym = YearMonth.of(entity.getYear(), entity.getMonth());
            return REDIRECT_MONTH + ym;
        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute(ERROR, e.getMessage());
            return redirectBack(referer);
        }
    }

    @PostMapping("/month/delete/{yearMonth}")
    public String deleteExpense(@PathVariable YearMonth yearMonth) {
        expenseManager.deleteMonthlyExpense(yearMonth);
        return REDIRECT;
    }

    @PostMapping("/month/edit/{yearMonth}")
    public String editMonth(@PathVariable YearMonth yearMonth, @RequestParam String expenseName,
            @RequestParam LocalDate startDate, @RequestParam(required = false) LocalDate endDate,
            RedirectAttributes redirectAttributes) {
        try {
            expenseManager.editMonth(yearMonth, expenseName, startDate, endDate);
        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute(ERROR, e.getMessage());
        }
        return REDIRECT;
    }

    @PostMapping("/month/toggleday")
    public String toggleDayDone(@RequestParam LocalDate date,
            @RequestHeader(value = "Referer", required = false) String referer,
            RedirectAttributes redirectAttributes) {
        try {
            MonthlyExpenseEntity entity = expenseManager.toggleDayDone(date);
            YearMonth ym = YearMonth.of(entity.getYear(), entity.getMonth());
            return REDIRECT_MONTH + ym;
        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute(ERROR, e.getMessage());
            return redirectBack(referer);
        }
    }

    @PostMapping("/month/toggledone/{yearMonth}")
    public String toggleMonthDone(@PathVariable YearMonth yearMonth, @RequestHeader(value = "Referer", required = false) String referer,
            RedirectAttributes redirectAttributes) {
        try {
            expenseManager.toggleMonthDone(yearMonth);
        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute(ERROR, e.getMessage());
        }
        return redirectBack(referer);
    }

    @PostMapping("/month/adjustbudget/{yearMonth}")
    public String adjustBudget(@PathVariable YearMonth yearMonth,
            @RequestParam PaymentType type,
            @RequestParam BigDecimal value,
            RedirectAttributes redirectAttributes) {
        try {
            expenseManager.adjustBudget(yearMonth, type, value);
        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute(ERROR, e.getMessage());
        }
        return REDIRECT_MONTH + yearMonth;
    }

    @PostMapping("/month/addsaving/{yearMonth}")
    public String addSaving(@PathVariable YearMonth yearMonth, @RequestParam String name, @RequestParam double percentage,
            RedirectAttributes redirectAttributes) {
        try {
            expenseManager.addSaving(yearMonth, name, percentage);
        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute(ERROR, e.getMessage());
        }
        return REDIRECT_MONTH + yearMonth;
    }

    @PostMapping("/month/removesaving/{savingId}")
    public String removeSaving(@PathVariable Long savingId,
            @RequestHeader(value = "Referer", required = false) String referer,
            RedirectAttributes redirectAttributes) {
        try {
            MonthlyExpenseEntity entity = expenseManager.removeSavingById(savingId);
            YearMonth ym = YearMonth.of(entity.getYear(), entity.getMonth());
            return REDIRECT_MONTH + ym;
        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute(ERROR, e.getMessage());
            return redirectBack(referer);
        }
    }

    @PostMapping("/month/editsaving/{savingId}")
    public String editSaving(@PathVariable Long savingId,
            @RequestParam String name,
            @RequestParam double percentage,
            @RequestHeader(value = "Referer", required = false) String referer,
            RedirectAttributes redirectAttributes) {
        try {
            MonthlyExpenseEntity entity = expenseManager.editSaving(savingId, name, percentage);
            YearMonth ym = YearMonth.of(entity.getYear(), entity.getMonth());
            return REDIRECT_MONTH + ym;
        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute(ERROR, e.getMessage());
            return redirectBack(referer);
        }
    }

    @PostMapping("/month/pullrecurring/{yearMonth}")
    public String pullRecurringIntoMonth(@PathVariable YearMonth yearMonth,
            @RequestParam List<Long> templateIds, RedirectAttributes redirectAttributes) {
        try {
            expenseManager.pullTemplatesIntoMonth(yearMonth, selectedTemplates(templateIds));
        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute(ERROR, e.getMessage());
        }
        return REDIRECT_MONTH + yearMonth;
    }

    @PostMapping("/month/paypending/{pendingId}")
    public String payPendingPayment(@PathVariable Long pendingId, @RequestParam LocalDate date,
            @RequestParam BigDecimal amount, @RequestHeader(value = "Referer", required = false) String referer,
            RedirectAttributes redirectAttributes) {
        try {
            MonthlyExpenseEntity entity = expenseManager.payPendingPayment(pendingId, date, amount);
            YearMonth ym = YearMonth.of(entity.getYear(), entity.getMonth());
            return REDIRECT_MONTH + ym;
        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute(ERROR, e.getMessage());
            return redirectBack(referer);
        }
    }

    @PostMapping("/month/skippending/{pendingId}")
    public String skipPendingPayment(@PathVariable Long pendingId,
            @RequestHeader(value = "Referer", required = false) String referer,
            RedirectAttributes redirectAttributes) {
        try {
            MonthlyExpenseEntity entity = expenseManager.removePendingPayment(pendingId);
            YearMonth ym = YearMonth.of(entity.getYear(), entity.getMonth());
            return REDIRECT_MONTH + ym;
        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute(ERROR, e.getMessage());
            return redirectBack(referer);
        }
    }
}
