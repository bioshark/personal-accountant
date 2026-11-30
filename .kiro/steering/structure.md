# Project Structure

Base package `org.roly.personalaccountant`:

| Package                 | Contents                                                                                                                                                                                                                                                                                             |
|-------------------------|------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| `config`                | `EndDateBackfillRunner` (startup data fix)                                                                                                                                                                                                                                                           |
| `domain.model.entity`   | JPA entities: `MonthlyExpenseEntity` (aggregate root, eager child collections), `PaymentEntity`, `IncomeEntity`, `SavingEntity`, `PendingPaymentEntity`, `RecurringPaymentTemplate`                                                                                                                  |
| `domain.model.dto`      | View/domain DTOs: `MonthlyExpenses`, `Payment`, `Income`, `Saving`, `OverallSumsTracker` (statistics), `DailyStatistics`, `Percentages`                                                                                                                                                              |
| `domain.model.services` | `ExpenseManager` (facade) delegating to `MonthlyExpenseService`, `PaymentService`, `IncomeService`, `SavingsService`, `PendingPaymentService`, `BudgetCalculatorService`; shared package-private `ExpenseManagerHelper`; `RecurringPaymentService`, `CategoryService` (jOOQ), `MonthClosedException` |
| `domain.repository`     | Spring Data repositories (`MonthlyExpenseRepository` with custom JPQL)                                                                                                                                                                                                                               |
| `domain.notifiers`      | `ReactiveList` + `Listener`: DTO lists notify `OverallSumsTracker` on add                                                                                                                                                                                                                            |
| `view.web`              | Thymeleaf controllers: `ExpenseWebController`, `RecurringPaymentWebController`                                                                                                                                                                                                                       |
| `view.rs`               | REST: `ExpenseController`, `ExpenseControllerAdvice` (400/409 as `ProblemDetail`), DTOs, mapper                                                                                                                                                                                                      |
| `utils`                 | `PaymentsGenerator` (month day generation, end-date resolution), logging helpers                                                                                                                                                                                                                     |

## Conventions

- Controllers only talk to `ExpenseManager`, `RecurringPaymentService` and `CategoryService`.
- Web controllers catch `IllegalArgumentException`, put the message in the `error` flash attribute and redirect back (Referer);
  `MonthClosedException` is handled by an `@ExceptionHandler`. Never let a user action end on a 500 page.
- `@Transactional` lives on the service methods, not the facade.
- Templates: `templates/index.html` (overview), `detail.html` (month), `recurring.html`, fragment `fragments/recurring-tabs.html`.
- Tests mirror the main packages under `src/test/java`; service tests are `@SpringBootTest`, controller tests `@WebMvcTest`.
