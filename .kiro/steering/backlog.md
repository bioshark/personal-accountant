---
inclusion: manual
---

# Backlog (problems to fix before new features)

Work top to bottom, one item at a time. Each item says where the problem is and what it causes; the fix is up to the owner.
Delete an item once it is done and tested. Feature ideas live in `roadmap.md`.

## 1. Data integrity & validation

- [ ] **Editing a saving still rejects valid percentages.**
    - Where: the second check in `OverallSumsTracker.editSavings` now compares against 100, but the first one (`percentage >
      unallocatedPercentage`) is still there, and `unallocatedPercentage` excludes the saving being edited.
    - Effect: unchanged, a saving at 60% still can't be lowered to 50%. `shouldEditSavingNameAndPercentage` was changed from 20% to 5%,
      which avoids the bug instead of covering it.
- [ ] **Skipping a pending payment after a manual budget overwrite ends on a 500.**
    - Decision: overwriting a budget and later skipping a pending payment is allowed; the owner re-adjusts the budget if needed.
    - Where: `MonthlyExpenseEntity.removeFromBudget` subtracts the pending amount from the overwritten budget. If the result is negative,
      the V5 check constraint rejects the save with a `DataIntegrityViolationException`. `skipPendingPayment` only catches
      `IllegalArgumentException`.
    - Effect: e.g. pull Rent (900), overwrite Fixed to 100, skip Rent: a white error page instead of a message, and the skip is not applied.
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

- [ ] **All child collections are `FetchType.EAGER`.**
    - Where: the five collections of `MonthlyExpenseEntity`.
    - Effect: every month load pulls everything; grows with years of data.
- [ ] **`EndDateBackfillRunner` does a migration's job at startup.**
    - Effect: a one-off data fix runs on every boot and isn't recorded in the Flyway history.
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
