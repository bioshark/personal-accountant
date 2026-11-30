---
inclusion: manual
---

# Backlog (problems to fix before new features)

Work top to bottom, one item at a time. Each item says where the problem is and what it causes; the fix is up to the owner.
Delete an item once it is done and tested. Feature ideas live in `roadmap.md`.

## 1. Data integrity & validation

- [ ] **Text is not validated on edit paths.**
    - Where: `editPayment` and `editIncome` set entity fields directly, bypassing the checks in `Payment`/`Income`. Month names (create and
      rename) and recurring-template names/categories have no length check. The forms cap input at 255 (`maxlength`), but that is not a
      server-side limit.
    - Effect: blank text can be stored; anything over 255 characters fails at the DB (`varchar(255)`) as an unhandled error.
- [ ] **Saving percentages are only partly validated.**
    - Where: `addSaving` rejects negative values, but not `NaN`/`Infinity`. `editSaving` checks nothing (see the TODO in
      `SavingsService.editSaving`).
    - Effect: savings can go negative or sum past 100%.
- [ ] **No database `CHECK` constraints.**
    - Effect: the DB accepts negative amounts, budgets and out-of-range percentages from any path that skips the service checks.
    - Note: query dev and prod DB copies for violating rows before adding constraints.
- [ ] **Duplicate recurring-template pulls (decision needed).**
    - Where: `pullTemplatesIntoMonth` adds a pending payment and raises the budget for every selected template, without checking what the
      month already has.
    - Effect: pulling "Rent" twice gives two pending Rent entries and doubles the fixed budget.
    - Decide: skip, reject, or allow duplicates.
- [ ] **Manual budget overwrite vs. pending templates (decision needed).**
    - Where: `adjustBudget` overwrites the budget; pulling a template adds to it; skipping a pending payment (`removePendingPayment`)
      subtracts from it.
    - Effect: after a manual overwrite, skipping subtracts from a number it was never part of, so the budget can end up too low or negative.
    - Decide: computed budget (manual base + template amounts), or stored budget with the subtraction clamped at 0.
- [ ] **Money is `double`.**
    - Where: every amount, value and budget in entities, DTOs, `OverallSumsTracker`, `DailyStatistics`, controllers; columns are `float(53)`.
    - Effect: rounding errors accumulate in sums (`0.1 + 0.2 != 0.3`); the projection and split compare totals.
    - Note: large cross-cutting change with a Flyway migration; do it after the migration tests exist. Open questions: rounding mode,
      whether daily allocations become `BigDecimal` too.

## 2. Tests

- [ ] **Migrations are never tested.**
    - Where: the test profile disables Flyway and uses `ddl-auto=create-drop`.
    - Effect: a broken migration only shows up when the app boots on a real DB (as happened with V2 and V3).
    - Missing: fresh DB V1→latest with `validate`; V2 category seeding/normalization; V3 native `ENUM` → VARCHAR (as in the 1.1.6 prod DB);
      V4 `month_done = false`; baselined DB records V1 without re-running it.
- [ ] **No `MonthlyExpenseRepositoryTest`.**
    - Missing: `findByDateInRange` (inside, both boundaries, before, after), `existsOverlappingMonth` (each overlap case, adjacent ranges,
      own id excluded, null id), `findSavingById`.
- [ ] **Web MVC behaviour is barely tested.**
    - Missing in `ExpenseWebController`: `detail` model (`projectedCashLeft`, `categories`, `defaultDate` clamping); `adjustBudget` with
      DAILY; `addIfAbsent` called on add/edit payment; out-of-range dates and unknown ids flash an error and redirect; `toggleMonthDone`
      redirect and unknown month; closed month flashes the error and the page hides mutation controls.
    - Missing in `RecurringPaymentWebController`: `categories`/`templateTypes` model, `addIfAbsent`, rejected input flashes an error.
- [ ] **REST endpoints are barely tested.**
    - Missing: `deleteExpense` success/not found; income, payment and saving add/remove/edit.
- [ ] **Service gaps.**
    - `editMonth` date change success and payments-outside-range rejection; `deleteMonthlyExpense` success/unknown; duplicate month on create.
    - Payment and income by-id remove/edit: success, unknown id, on-boundary date; `removeIncome` by fields.
    - Closed-month lock on by-id mutations (`editPayment`, `removePaymentById`, `editIncome`, `removeIncomeById`, `editSaving`,
      `removeSavingById`, `payPendingPayment`, `removePendingPayment`).
    - `toggleDayDone` mark/unmark/persist; savings add/exceed/remove/values; pending pay/skip and totals; `adjustBudget` per type and getters.
    - `RecurringPaymentService` add/edit/unknown/delete/list; `CategoryService` duplicate insert and `listActive` after add.
    - Unit: `PaymentsGenerator.initializeEmptyMonth`; `MonthlyExpenses` `computeMonth`, `getEndDate`, per-category grouping and sums.

## 3. Persistence & architecture

- [ ] **`findAll()` child-id scans.**
    - Where: `removePaymentById`, `editPayment`, `removeIncomeById`, `editIncome`, `removeSavingById`, `ExpenseManagerHelper.getEntityById`
      (pending payments). `editSaving` already uses `findSavingById`.
    - Effect: each of these loads the whole database to change one row.
- [ ] **All child collections are `FetchType.EAGER`.**
    - Where: the five collections of `MonthlyExpenseEntity`.
    - Effect: every month load pulls everything; grows with years of data.
- [ ] **`EndDateBackfillRunner` does a migration's job at startup.**
    - Effect: a one-off data fix runs on every boot and isn't recorded in the Flyway history.
- [ ] **`ThreadConfig` is dead configuration.**
    - Where: it activates on `spring.thread-executor=virtual`, but `application.properties` sets `spring.threads.virtual.enabled=true`.
    - Effect: the class and `ThreadConfigTest` never take effect; virtual threads come from Spring Boot itself.
- [ ] **`detail.html` is large and repetitive.**
    - Effect: repeated cards/modals and inline CSS/JS make every UI change harder.

## 4. Operational

- [ ] **README is only a title.**
    - Missing: setup, running, DB backup/recovery, migrations, release, local-only security note.
- [ ] **IDE reformat can change applied migrations.**
    - Where: reformat-on-commit includes `src/main/resources/db/migration`.
    - Effect: a changed checksum breaks boot (happened with V4).

## 5. Security (before any use beyond this machine)

- [ ] **Server isn't bound to localhost.** No `server.address`, so it listens on all interfaces.
- [ ] **H2 console is always on.** `spring.h2.console.enabled=true` in the default profile.
- [ ] **DB uses `sa` with an empty password.**
- [ ] **No authentication and no CSRF protection** on pages and mutation endpoints.
- Blocks: distributing the app to others, a remote DB, a PWA for others, the iOS companion.
